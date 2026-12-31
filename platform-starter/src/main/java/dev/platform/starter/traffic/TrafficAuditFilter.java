package dev.platform.starter.traffic;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.platform.starter.config.DynamicConfigService;
import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.context.Scope;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

public class TrafficAuditFilter extends OncePerRequestFilter {

    public static final String TRAFFIC_AUDIT_LOGGER_NAME = "traffic.auditor";
    private static final String REDACTED = "***REDACTED***";
    private static final String TRUNCATED_SUFFIX = "...[truncated]";
    private static final String EVENT_TYPE = "TRAFFIC_AUDIT";

    private static final Logger auditLog = LoggerFactory.getLogger(TRAFFIC_AUDIT_LOGGER_NAME);
    private static final Logger internalLog = LoggerFactory.getLogger(TrafficAuditFilter.class);

    private final PlatformTrafficAuditProperties properties;
    private final DynamicConfigService dynamicConfigService;
    private final ObjectMapper objectMapper;
    private final Set<String> normalizedSensitiveHeaders;

    public TrafficAuditFilter(
            PlatformTrafficAuditProperties properties,
            DynamicConfigService dynamicConfigService,
            ObjectMapper objectMapper) {
        this.properties = properties;
        this.dynamicConfigService = dynamicConfigService;
        this.objectMapper = objectMapper;
        this.normalizedSensitiveHeaders = properties.getSensitiveHeaders().stream()
                .map(h -> h.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        for (String prefix : properties.getExcludedPathPrefixes()) {
            if (uri != null && uri.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!isAuditActive(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        ContentCachingRequestWrapper requestWrapper =
                new ContentCachingRequestWrapper(request, properties.getMaxBodyLength() + 1);
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);

        Span currentSpan = Span.current();
        currentSpan.setAttribute(properties.getBaggageKey(), true);

        Baggage updatedBaggage = Baggage.current().toBuilder()
                .put(properties.getBaggageKey(), "true")
                .build();

        long startNanos = System.nanoTime();
        try (Scope ignored = updatedBaggage.makeCurrent()) {
            filterChain.doFilter(requestWrapper, responseWrapper);
        } finally {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            emitAuditRecord(requestWrapper, responseWrapper, currentSpan.getSpanContext(), durationMs);
            responseWrapper.copyBodyToResponse();
        }
    }

    private boolean isAuditActive(HttpServletRequest request) {
        String headerValue = request.getHeader(properties.getHeaderName());
        if ("true".equalsIgnoreCase(headerValue)) {
            return true;
        }
        String baggageValue = Baggage.current().getEntryValue(properties.getBaggageKey());
        if ("true".equalsIgnoreCase(baggageValue)) {
            return true;
        }
        return dynamicConfigService.isEnabled(properties.getFlagKey(), false);
    }

    private void emitAuditRecord(
            ContentCachingRequestWrapper request,
            ContentCachingResponseWrapper response,
            SpanContext spanContext,
            long durationMs) {
        try {
            TrafficAuditRecord record = new TrafficAuditRecord(
                    EVENT_TYPE,
                    Instant.now(),
                    spanContext.isValid() ? spanContext.getTraceId() : "",
                    spanContext.isValid() ? spanContext.getSpanId() : "",
                    request.getMethod(),
                    request.getRequestURI(),
                    request.getQueryString(),
                    response.getStatus(),
                    durationMs,
                    extractRequestHeaders(request),
                    extractBody(request.getContentAsByteArray(), request.getCharacterEncoding()),
                    extractResponseHeaders(response),
                    extractBody(response.getContentAsByteArray(), response.getCharacterEncoding()));
            auditLog.info(objectMapper.writeValueAsString(record));
        } catch (Exception ex) {
            internalLog.warn("Failed to emit traffic audit log entry", ex);
        }
    }

    private Map<String, String> extractRequestHeaders(HttpServletRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        for (String name : Collections.list(request.getHeaderNames())) {
            String value = isSensitive(name)
                    ? REDACTED
                    : String.join(", ", Collections.list(request.getHeaders(name)));
            headers.put(name, value);
        }
        return headers;
    }

    private Map<String, String> extractResponseHeaders(HttpServletResponse response) {
        Map<String, String> headers = new LinkedHashMap<>();
        for (String name : response.getHeaderNames()) {
            String value = isSensitive(name) ? REDACTED : String.join(", ", response.getHeaders(name));
            headers.put(name, value);
        }
        return headers;
    }

    private boolean isSensitive(String headerName) {
        return normalizedSensitiveHeaders.contains(headerName.toLowerCase(Locale.ROOT));
    }

    private String extractBody(byte[] bytes, String encoding) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        Charset charset = resolveCharset(encoding);
        int maxLen = properties.getMaxBodyLength();
        if (bytes.length <= maxLen) {
            return new String(bytes, charset);
        }
        return new String(bytes, 0, maxLen, charset) + TRUNCATED_SUFFIX;
    }

    private Charset resolveCharset(String encoding) {
        if (encoding == null || encoding.isBlank()) {
            return StandardCharsets.UTF_8;
        }
        try {
            return Charset.forName(encoding);
        } catch (Exception ex) {
            return StandardCharsets.UTF_8;
        }
    }
}

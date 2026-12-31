package dev.platform.starter.traffic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.platform.starter.config.DynamicConfigService;
import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.context.Scope;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class TrafficAuditFilterTest {

    private ListAppender<ILoggingEvent> appender;
    private Logger auditLogger;
    private ObjectMapper objectMapper;
    private DynamicConfigService configService;
    private PlatformTrafficAuditProperties properties;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        configService = mock(DynamicConfigService.class);
        properties = new PlatformTrafficAuditProperties();
        auditLogger = (Logger) LoggerFactory.getLogger(TrafficAuditFilter.TRAFFIC_AUDIT_LOGGER_NAME);
        appender = new ListAppender<>();
        appender.start();
        auditLogger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        auditLogger.detachAppender(appender);
    }

    @Test
    void doesNotEmitLogWhenInactive() throws Exception {
        when(configService.isEnabled("traffic_audit_enabled", false)).thenReturn(false);
        TrafficAuditFilter filter = new TrafficAuditFilter(properties, configService, objectMapper);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/greeting");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> res.getWriter().write("ok"));

        assertThat(appender.list).isEmpty();
        assertThat(response.getContentAsString()).isEqualTo("ok");
    }

    @Test
    void auditsMasksSensitiveHeadersTruncatesBodyAndPropagatesBaggageOnHeaderTrigger() throws Exception {
        when(configService.isEnabled("traffic_audit_enabled", false)).thenReturn(false);
        properties.setMaxBodyLength(10);
        TrafficAuditFilter filter = new TrafficAuditFilter(properties, configService, objectMapper);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/items");
        request.addHeader("X-Traffic-Audit", "true");
        request.addHeader("Authorization", "Bearer super-secret-jwt");
        request.addHeader("X-Custom", "visible-value");
        request.setContent("{\"name\":\"very-long-item-name\"}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        String[] observedBaggage = new String[1];
        FilterChain chain = (req, res) -> {
            observedBaggage[0] = Baggage.current().getEntryValue("traffic.audit");
            req.getInputStream().readAllBytes();
            HttpServletResponse httpRes = (HttpServletResponse) res;
            httpRes.setStatus(201);
            httpRes.setHeader("Set-Cookie", "session=secret");
            httpRes.getWriter().write("{\"id\":\"1234567890\"}");
        };

        filter.doFilter(request, response, chain);

        assertThat(observedBaggage[0]).isEqualTo("true");
        assertThat(response.getContentAsString()).isEqualTo("{\"id\":\"1234567890\"}");
        assertThat(appender.list).hasSize(1);

        JsonNode json = objectMapper.readTree(appender.list.get(0).getFormattedMessage());
        assertThat(json.get("event_type").asText()).isEqualTo("TRAFFIC_AUDIT");
        assertThat(json.get("status").asInt()).isEqualTo(201);
        assertThat(json.get("request_headers").get("Authorization").asText()).isEqualTo("***REDACTED***");
        assertThat(json.get("request_headers").get("X-Custom").asText()).isEqualTo("visible-value");
        assertThat(json.get("response_headers").get("Set-Cookie").asText()).isEqualTo("***REDACTED***");
        assertThat(json.get("request_body").asText()).endsWith("...[truncated]");
        assertThat(json.get("response_body").asText()).endsWith("...[truncated]");
    }

    @Test
    void activatesOnDynamicConfigFlagOrOtelBaggageAndSkipsActuator() throws Exception {
        when(configService.isEnabled("traffic_audit_enabled", false)).thenReturn(true);
        TrafficAuditFilter filter = new TrafficAuditFilter(properties, configService, objectMapper);

        MockHttpServletRequest actuatorRequest = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse actuatorResponse = new MockHttpServletResponse();
        filter.doFilter(actuatorRequest, actuatorResponse, (req, res) -> res.getWriter().write("UP"));
        assertThat(appender.list).isEmpty();

        when(configService.isEnabled("traffic_audit_enabled", false)).thenReturn(false);
        Baggage baggage = Baggage.builder().put("traffic.audit", "true").build();
        MockHttpServletRequest baggageRequest = new MockHttpServletRequest("GET", "/api/v1/items");
        MockHttpServletResponse baggageResponse = new MockHttpServletResponse();
        try (Scope ignored = baggage.makeCurrent()) {
            filter.doFilter(baggageRequest, baggageResponse, (req, res) -> res.getWriter().write("[]"));
        }
        assertThat(appender.list).hasSize(1);
    }
}

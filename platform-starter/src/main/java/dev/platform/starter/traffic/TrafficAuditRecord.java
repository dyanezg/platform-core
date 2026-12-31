package dev.platform.starter.traffic;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Map;

public record TrafficAuditRecord(
        @JsonProperty("event_type") String eventType,
        Instant timestamp,
        @JsonProperty("trace_id") String traceId,
        @JsonProperty("span_id") String spanId,
        String method,
        String path,
        String query,
        int status,
        @JsonProperty("duration_ms") long durationMs,
        @JsonProperty("request_headers") Map<String, String> requestHeaders,
        @JsonProperty("request_body") String requestBody,
        @JsonProperty("response_headers") Map<String, String> responseHeaders,
        @JsonProperty("response_body") String responseBody) {}

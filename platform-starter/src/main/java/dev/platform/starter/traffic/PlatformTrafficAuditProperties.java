package dev.platform.starter.traffic;

import java.util.List;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.traffic-audit")
public class PlatformTrafficAuditProperties {

    private boolean enabled = true;
    private String headerName = "X-Traffic-Audit";
    private String baggageKey = "traffic.audit";
    private String flagKey = "traffic_audit_enabled";
    private int maxBodyLength = 4096;
    private List<String> excludedPathPrefixes = List.of("/actuator");
    private Set<String> sensitiveHeaders =
            Set.of("authorization", "cookie", "set-cookie", "x-api-key", "proxy-authorization");

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getHeaderName() {
        return headerName;
    }

    public void setHeaderName(String headerName) {
        this.headerName = headerName;
    }

    public String getBaggageKey() {
        return baggageKey;
    }

    public void setBaggageKey(String baggageKey) {
        this.baggageKey = baggageKey;
    }

    public String getFlagKey() {
        return flagKey;
    }

    public void setFlagKey(String flagKey) {
        this.flagKey = flagKey;
    }

    public int getMaxBodyLength() {
        return maxBodyLength;
    }

    public void setMaxBodyLength(int maxBodyLength) {
        this.maxBodyLength = maxBodyLength;
    }

    public List<String> getExcludedPathPrefixes() {
        return excludedPathPrefixes;
    }

    public void setExcludedPathPrefixes(List<String> excludedPathPrefixes) {
        this.excludedPathPrefixes = excludedPathPrefixes;
    }

    public Set<String> getSensitiveHeaders() {
        return sensitiveHeaders;
    }

    public void setSensitiveHeaders(Set<String> sensitiveHeaders) {
        this.sensitiveHeaders = sensitiveHeaders;
    }
}

package dev.platform.starter.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.security")
public class PlatformSecurityProperties {

    private boolean enabled = true;
    private String issuerUri;
    private String audience;
    private String actuatorScope = "admin:actuator";
    private List<String> publicPaths = List.of("/actuator/health", "/actuator/health/**", "/actuator/info");

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getIssuerUri() {
        return issuerUri;
    }

    public void setIssuerUri(String issuerUri) {
        this.issuerUri = issuerUri;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public String getActuatorScope() {
        return actuatorScope;
    }

    public void setActuatorScope(String actuatorScope) {
        this.actuatorScope = actuatorScope;
    }

    public List<String> getPublicPaths() {
        return publicPaths;
    }

    public void setPublicPaths(List<String> publicPaths) {
        this.publicPaths = publicPaths;
    }
}

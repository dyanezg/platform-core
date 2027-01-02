package dev.platform.starter.admin;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.admin")
public class PlatformAdminProperties {

    private boolean enabled = false;
    private String serverUrl;
    private String serviceBaseUrl;
    private String exposedEndpoints =
            "health,info,loggers,env,beans,caches,mappings,metrics,threaddump,scheduledtasks";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public void setServerUrl(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    public String getServiceBaseUrl() {
        return serviceBaseUrl;
    }

    public void setServiceBaseUrl(String serviceBaseUrl) {
        this.serviceBaseUrl = serviceBaseUrl;
    }

    public String getExposedEndpoints() {
        return exposedEndpoints;
    }

    public void setExposedEndpoints(String exposedEndpoints) {
        this.exposedEndpoints = exposedEndpoints;
    }
}

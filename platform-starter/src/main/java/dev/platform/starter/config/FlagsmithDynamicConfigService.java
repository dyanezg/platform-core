package dev.platform.starter.config;

import com.flagsmith.FlagsmithClient;
import com.flagsmith.models.Flags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;

public class FlagsmithDynamicConfigService implements DynamicConfigService, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(FlagsmithDynamicConfigService.class);

    private final FlagsmithClient flagsmithClient;

    public FlagsmithDynamicConfigService(FlagsmithClient flagsmithClient) {
        this.flagsmithClient = flagsmithClient;
    }

    @Override
    public boolean isEnabled(String key, boolean defaultValue) {
        try {
            Flags flags = flagsmithClient.getEnvironmentFlags();
            if (flags == null || flags.getFlags() == null || !flags.getFlags().containsKey(key)) {
                return defaultValue;
            }
            return flags.isFeatureEnabled(key);
        } catch (Exception ex) {
            log.warn("Failed to evaluate boolean feature '{}', returning default {}", key, defaultValue, ex);
            return defaultValue;
        }
    }

    @Override
    public String getString(String key, String defaultValue) {
        try {
            Flags flags = flagsmithClient.getEnvironmentFlags();
            if (flags == null || flags.getFlags() == null || !flags.getFlags().containsKey(key)) {
                return defaultValue;
            }
            Object value = flags.getFeatureValue(key);
            return value != null ? value.toString() : defaultValue;
        } catch (Exception ex) {
            log.warn("Failed to evaluate string feature '{}', returning default", key, ex);
            return defaultValue;
        }
    }

    @Override
    public void destroy() {
        flagsmithClient.close();
    }
}

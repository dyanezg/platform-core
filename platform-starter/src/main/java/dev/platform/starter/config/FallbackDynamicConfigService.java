package dev.platform.starter.config;

public class FallbackDynamicConfigService implements DynamicConfigService {

    @Override
    public boolean isEnabled(String key, boolean defaultValue) {
        return defaultValue;
    }

    @Override
    public String getString(String key, String defaultValue) {
        return defaultValue;
    }
}

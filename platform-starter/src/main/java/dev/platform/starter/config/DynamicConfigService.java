package dev.platform.starter.config;

public interface DynamicConfigService {

    boolean isEnabled(String key, boolean defaultValue);

    String getString(String key, String defaultValue);
}

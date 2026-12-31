package dev.platform.starter.config;

import com.flagsmith.FlagsmithClient;
import com.flagsmith.config.FlagsmithCacheConfig;
import com.flagsmith.config.FlagsmithConfig;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

@AutoConfiguration
@EnableConfigurationProperties(PlatformConfigProperties.class)
public class PlatformDynamicConfigAutoConfiguration {

    private static final Logger log = LoggerFactory.getLogger(PlatformDynamicConfigAutoConfiguration.class);

    @Bean
    @ConditionalOnMissingBean(DynamicConfigService.class)
    public DynamicConfigService dynamicConfigService(PlatformConfigProperties properties, Environment environment) {
        PlatformConfigProperties.Flagsmith flagsmith = properties.getFlagsmith();
        String apiKey = StringUtils.hasText(flagsmith.getApiKey())
                ? flagsmith.getApiKey()
                : environment.getProperty("FLAGSMITH_API_KEY");

        if (!StringUtils.hasText(apiKey)) {
            log.info("No Flagsmith API key configured; using fallback DynamicConfigService");
            return new FallbackDynamicConfigService();
        }

        FlagsmithConfig.Builder configBuilder = FlagsmithConfig.newBuilder()
                .connectTimeout(flagsmith.getTimeoutMillis())
                .readTimeout(flagsmith.getTimeoutMillis())
                .writeTimeout(flagsmith.getTimeoutMillis());

        if (StringUtils.hasText(flagsmith.getApiUrl())) {
            configBuilder.baseUri(flagsmith.getApiUrl());
        }

        FlagsmithCacheConfig cacheConfig = FlagsmithCacheConfig.newBuilder()
                .expireAfterWrite(Math.max(1, flagsmith.getCacheTtlSeconds()), TimeUnit.SECONDS)
                .maxSize(100)
                .enableEnvLevelCaching("platform-env")
                .build();

        FlagsmithClient client = FlagsmithClient.newBuilder()
                .setApiKey(apiKey)
                .withConfiguration(configBuilder.build())
                .withCache(cacheConfig)
                .build();

        log.info("Flagsmith DynamicConfigService initialized with cache TTL {}s", flagsmith.getCacheTtlSeconds());
        return new FlagsmithDynamicConfigService(client);
    }
}

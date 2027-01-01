package dev.platform.starter.traffic;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.platform.starter.config.DynamicConfigService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "platform.traffic-audit", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(PlatformTrafficAuditProperties.class)
public class PlatformTrafficAuditAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(TrafficAuditFilter.class)
    public TrafficAuditFilter trafficAuditFilter(
            PlatformTrafficAuditProperties properties,
            DynamicConfigService dynamicConfigService,
            ObjectMapper objectMapper) {
        return new TrafficAuditFilter(properties, dynamicConfigService, objectMapper);
    }

    @Bean
    public FilterRegistrationBean<TrafficAuditFilter> trafficAuditFilterRegistration(TrafficAuditFilter filter) {
        FilterRegistrationBean<TrafficAuditFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setOrder(SecurityProperties.DEFAULT_FILTER_ORDER - 10);
        return registration;
    }
}

package dev.platform.starter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import dev.platform.starter.config.DynamicConfigService;
import dev.platform.starter.config.FallbackDynamicConfigService;
import dev.platform.starter.config.PlatformDynamicConfigAutoConfiguration;
import dev.platform.starter.error.PlatformExceptionHandler;
import dev.platform.starter.error.PlatformWebAutoConfiguration;
import dev.platform.starter.security.PlatformSecurityAutoConfiguration;
import dev.platform.starter.traffic.PlatformTrafficAuditAutoConfiguration;
import dev.platform.starter.traffic.TrafficAuditFilter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

class PlatformAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    JacksonAutoConfiguration.class,
                    WebMvcAutoConfiguration.class,
                    SecurityAutoConfiguration.class,
                    PlatformDynamicConfigAutoConfiguration.class,
                    PlatformSecurityAutoConfiguration.class,
                    PlatformTrafficAuditAutoConfiguration.class,
                    PlatformWebAutoConfiguration.class));

    @Test
    void registersAllStarterBeansWithFallbackConfigWhenFlagsmithKeyIsAbsent() {
        contextRunner
                .withBean(JwtDecoder.class, () -> mock(JwtDecoder.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(DynamicConfigService.class);
                    assertThat(context.getBean(DynamicConfigService.class))
                            .isInstanceOf(FallbackDynamicConfigService.class);
                    assertThat(context).hasSingleBean(SecurityFilterChain.class);
                    assertThat(context).hasSingleBean(TrafficAuditFilter.class);
                    FilterRegistrationBean<?> registration =
                            context.getBean("trafficAuditFilterRegistration", FilterRegistrationBean.class);
                    assertThat(registration.getOrder()).isLessThan(SecurityProperties.DEFAULT_FILTER_ORDER);
                    assertThat(context).hasSingleBean(PlatformExceptionHandler.class);
                });
    }

    @Test
    void disablesTrafficAuditWhenPropertyIsFalse() {
        contextRunner
                .withBean(JwtDecoder.class, () -> mock(JwtDecoder.class))
                .withPropertyValues("platform.traffic-audit.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(TrafficAuditFilter.class));
    }
}

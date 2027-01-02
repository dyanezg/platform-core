package dev.platform.starter.security;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.Filter;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.DispatcherServletAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class PlatformSecurityAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    JacksonAutoConfiguration.class,
                    HttpMessageConvertersAutoConfiguration.class,
                    DispatcherServletAutoConfiguration.class,
                    WebMvcAutoConfiguration.class,
                    SecurityAutoConfiguration.class,
                    PlatformSecurityAutoConfiguration.class))
            .withUserConfiguration(TestControllersConfig.class);

    @Test
    void protectsActuatorEndpointsWithAdminActuatorScopeWhileKeepingHealthPublic() {
        JwtDecoder jwtDecoder = mock(JwtDecoder.class);
        when(jwtDecoder.decode("business-token")).thenReturn(jwt("read:items"));
        when(jwtDecoder.decode("admin-token")).thenReturn(jwt("admin:actuator"));

        contextRunner
                .withBean(JwtDecoder.class, () -> jwtDecoder)
                .run(context -> {
                    Filter securityFilterChain = context.getBean("springSecurityFilterChain", Filter.class);
                    MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                            .addFilters(securityFilterChain)
                            .build();

                    mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
                    mockMvc.perform(get("/actuator/info")).andExpect(status().isOk());

                    mockMvc.perform(get("/actuator/loggers")).andExpect(status().isUnauthorized());

                    mockMvc.perform(get("/actuator/loggers").header("Authorization", "Bearer business-token"))
                            .andExpect(status().isForbidden());

                    mockMvc.perform(get("/actuator/loggers").header("Authorization", "Bearer admin-token"))
                            .andExpect(status().isOk());

                    mockMvc.perform(get("/api/v1/demo").header("Authorization", "Bearer business-token"))
                            .andExpect(status().isOk());
                });
    }

    private static Jwt jwt(String scope) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("sub", "client@clients")
                .claim("scope", scope)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }

    @Configuration
    static class TestControllersConfig {

        @Bean
        TestEndpointsController testEndpointsController() {
            return new TestEndpointsController();
        }
    }

    @RestController
    static class TestEndpointsController {

        @GetMapping("/actuator/health")
        String health() {
            return "UP";
        }

        @GetMapping("/actuator/info")
        String info() {
            return "info";
        }

        @GetMapping("/actuator/loggers")
        String loggers() {
            return "loggers";
        }

        @GetMapping("/api/v1/demo")
        String demo() {
            return "demo";
        }
    }
}

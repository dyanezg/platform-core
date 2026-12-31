package dev.platform.starter.observability;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.env.MockEnvironment;

class PlatformEnvironmentPostProcessorTest {

    private final PlatformEnvironmentPostProcessor postProcessor = new PlatformEnvironmentPostProcessor();

    @Test
    void setsDefaultsAndDisablesOtelSdkWhenNoEndpointIsConfigured() {
        MockEnvironment environment = new MockEnvironment();

        postProcessor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("management.endpoint.health.probes.enabled")).isEqualTo("true");
        assertThat(environment.getProperty("otel.exporter.otlp.protocol")).isEqualTo("http/protobuf");
        assertThat(environment.getProperty("otel.sdk.disabled")).isEqualTo("true");
    }

    @Test
    void keepsOtelSdkEnabledAndMapsAuth0EnvDefaultsWhenPresent() {
        MockEnvironment environment = new MockEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test-env", Map.of(
                "OTEL_EXPORTER_OTLP_ENDPOINT", "https://otlp.example.com/otlp",
                "AUTH0_ISSUER_URI", "https://tenant.auth0.com/",
                "AUTH0_AUDIENCE", "https://api.example.dev")));

        postProcessor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("otel.sdk.disabled")).isNull();
        assertThat(environment.getProperty("platform.security.issuer-uri")).isEqualTo("https://tenant.auth0.com/");
        assertThat(environment.getProperty("platform.security.audience")).isEqualTo("https://api.example.dev");
    }
}

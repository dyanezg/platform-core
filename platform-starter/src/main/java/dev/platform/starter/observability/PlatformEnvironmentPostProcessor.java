package dev.platform.starter.observability;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

public class PlatformEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "platformStarterDefaults";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> defaults = new LinkedHashMap<>();
        defaults.put("management.endpoints.web.exposure.include", "health,info");
        defaults.put("management.endpoint.health.probes.enabled", "true");
        defaults.put("management.health.livenessState.enabled", "true");
        defaults.put("management.health.readinessState.enabled", "true");
        defaults.put("spring.mvc.problemdetails.enabled", "true");
        defaults.put("otel.exporter.otlp.protocol", "http/protobuf");
        defaults.put("otel.logs.exporter", "otlp");
        defaults.put("otel.metrics.exporter", "otlp");
        defaults.put("otel.traces.exporter", "otlp");

        String appEnv = environment.getProperty("APP_ENV", environment.getProperty("app.env", "local"));
        defaults.put("otel.resource.attributes", "deployment.environment=" + appEnv);

        String otlpEndpoint = environment.getProperty(
                "otel.exporter.otlp.endpoint", environment.getProperty("OTEL_EXPORTER_OTLP_ENDPOINT", ""));
        if (!StringUtils.hasText(otlpEndpoint)) {
            defaults.put("otel.sdk.disabled", "true");
        }

        String auth0Issuer = environment.getProperty("AUTH0_ISSUER_URI");
        if (StringUtils.hasText(auth0Issuer)) {
            defaults.put("platform.security.issuer-uri", auth0Issuer);
        }
        String auth0Audience = environment.getProperty("AUTH0_AUDIENCE");
        if (StringUtils.hasText(auth0Audience)) {
            defaults.put("platform.security.audience", auth0Audience);
        }

        environment.getPropertySources().addLast(new MapPropertySource(PROPERTY_SOURCE_NAME, defaults));
    }
}

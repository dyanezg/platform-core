package dev.platform.starter.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.flagsmith.FlagsmithClient;
import com.flagsmith.models.BaseFlag;
import com.flagsmith.models.Flags;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FlagsmithDynamicConfigServiceTest {

    @Test
    void returnsFlagValuesFromFlagsmithClient() throws Exception {
        FlagsmithClient client = mock(FlagsmithClient.class);
        Flags flags = mock(Flags.class);
        when(client.getEnvironmentFlags()).thenReturn(flags);
        when(flags.getFlags()).thenReturn(Map.of(
                "traffic_audit_enabled", mock(BaseFlag.class),
                "greeting_message", mock(BaseFlag.class)));
        when(flags.isFeatureEnabled("traffic_audit_enabled")).thenReturn(true);
        when(flags.getFeatureValue("greeting_message")).thenReturn("Hola desde DEV");

        FlagsmithDynamicConfigService service = new FlagsmithDynamicConfigService(client);

        assertThat(service.isEnabled("traffic_audit_enabled", false)).isTrue();
        assertThat(service.isEnabled("missing_flag", true)).isTrue();
        assertThat(service.getString("greeting_message", "default")).isEqualTo("Hola desde DEV");
        assertThat(service.getString("missing_key", "default")).isEqualTo("default");
    }

    @Test
    void fallsBackToDefaultWhenFlagsmithThrows() throws Exception {
        FlagsmithClient client = mock(FlagsmithClient.class);
        when(client.getEnvironmentFlags()).thenThrow(new RuntimeException("network down"));

        FlagsmithDynamicConfigService service = new FlagsmithDynamicConfigService(client);

        assertThat(service.isEnabled("traffic_audit_enabled", false)).isFalse();
        assertThat(service.getString("greeting_message", "fallback-greeting")).isEqualTo("fallback-greeting");
    }

    @Test
    void fallbackServiceReturnsProvidedDefaults() {
        FallbackDynamicConfigService service = new FallbackDynamicConfigService();

        assertThat(service.isEnabled("traffic_audit_enabled", true)).isTrue();
        assertThat(service.isEnabled("unknown_flag", false)).isFalse();
        assertThat(service.getString("greeting_message", "Hola local")).isEqualTo("Hola local");
    }
}

package dev.platform.starter.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class AudienceValidatorTest {

    private final AudienceValidator validator = new AudienceValidator("https://api.platform-pilot.dev");

    @Test
    void succeedsWhenExpectedAudienceIsPresent() {
        Jwt jwt = buildJwt(List.of("https://api.platform-pilot.dev", "https://other.example"));

        OAuth2TokenValidatorResult result = validator.validate(jwt);

        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void failsWhenExpectedAudienceIsMissing() {
        Jwt jwt = buildJwt(List.of("https://other.example"));

        OAuth2TokenValidatorResult result = validator.validate(jwt);

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void failsWhenAudienceClaimIsAbsent() {
        Jwt jwt = buildJwt(null);

        OAuth2TokenValidatorResult result = validator.validate(jwt);

        assertThat(result.hasErrors()).isTrue();
    }

    private Jwt buildJwt(List<String> audiences) {
        Map<String, Object> claims = audiences == null
                ? Map.of("sub", "user-1")
                : Map.of("sub", "user-1", "aud", audiences);
        return new Jwt("token", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "RS256"), claims);
    }
}

package dev.platform.starter.security;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

public class IssuerUriPresentCondition implements Condition {

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String issuerUri = context.getEnvironment().getProperty("platform.security.issuer-uri");
        return StringUtils.hasText(issuerUri);
    }
}

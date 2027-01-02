package dev.platform.starter.admin;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@AutoConfiguration
@EnableConfigurationProperties(PlatformAdminProperties.class)
public class PlatformAdminAutoConfiguration {}

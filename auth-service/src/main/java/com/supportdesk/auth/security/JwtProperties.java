package com.supportdesk.auth.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "supportdesk.jwt")
public record JwtProperties(String issuer, @DefaultValue("15m") Duration accessTokenTtl) {}
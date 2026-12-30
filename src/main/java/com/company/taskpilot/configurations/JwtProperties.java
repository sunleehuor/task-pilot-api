package com.company.taskpilot.configurations;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration properties for separated system and user JWT secrets and expirations. */
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(TokenConfig system, TokenConfig user) {

  public record TokenConfig(
      String accessSecret,
      long accessExpirationMs,
      String refreshSecret,
      long refreshExpirationMs) {}
}

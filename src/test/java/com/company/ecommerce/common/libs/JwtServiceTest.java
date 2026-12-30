package com.company.ecommerce.common.libs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.company.ecommerce.configurations.JwtProperties;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

  private final JwtService jwtService =
      new JwtService(
          new JwtProperties(
              new JwtProperties.TokenConfig(
                  "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
                  60000L,
                  "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210",
                  120000L),
              new JwtProperties.TokenConfig(
                  "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                  60000L,
                  "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                  240000L)));

  @Test
  void systemAndUserTokensAreIsolatedBySecretKeys() {
    UUID uuid = UUID.randomUUID();
    String systemAccess = jwtService.generateSystemAccessToken(uuid);
    String systemRefresh = jwtService.generateSystemRefreshToken(uuid);
    String userAccess = jwtService.generateUserAccessToken(uuid);
    String userRefresh = jwtService.generateUserRefreshToken(uuid);

    assertThat(jwtService.isSystemAccessTokenValid(systemAccess, uuid)).isTrue();
    assertThat(jwtService.isSystemRefreshTokenValid(systemRefresh, uuid)).isTrue();
    assertThat(jwtService.isUserAccessTokenValid(userAccess, uuid)).isTrue();
    assertThat(jwtService.isUserRefreshTokenValid(userRefresh, uuid)).isTrue();

    assertThatThrownBy(() -> jwtService.isUserAccessTokenValid(systemAccess, uuid))
        .isInstanceOf(JwtException.class);
    assertThatThrownBy(() -> jwtService.isSystemAccessTokenValid(userAccess, uuid))
        .isInstanceOf(JwtException.class);
    assertThatThrownBy(() -> jwtService.isSystemAccessTokenValid(systemRefresh, uuid))
        .isInstanceOf(JwtException.class);
  }

  @Test
  void refreshExpirationMsAreSeparatedBySystemAndUser() {
    assertThat(jwtService.getSystemRefreshExpirationMs()).isEqualTo(120000L);
    assertThat(jwtService.getUserRefreshExpirationMs()).isEqualTo(240000L);
  }
}

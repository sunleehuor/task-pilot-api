package com.company.ecommerce.common.libs;

import com.company.ecommerce.configurations.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import javax.crypto.SecretKey;
import lombok.Getter;
import org.springframework.stereotype.Service;

/**
 * Service for generating, parsing, and validating separated system and user JWT access/refresh
 * tokens.
 */
@Service
public class JwtService {

  private static final String TOKEN_TYPE_CLAIM = "type";
  private static final String ACCESS_TOKEN_TYPE = "access";
  private static final String REFRESH_TOKEN_TYPE = "refresh";

  private final SecretKey systemAccessKey;
  @Getter private final long systemAccessExpirationMs;
  private final SecretKey systemRefreshKey;
  @Getter private final long systemRefreshExpirationMs;

  private final SecretKey userAccessKey;
  private final long userAccessExpirationMs;
  private final SecretKey userRefreshKey;
  @Getter private final long userRefreshExpirationMs;

  public JwtService(JwtProperties jwtProperties) {
    this.systemAccessKey = toSecretKey(jwtProperties.system().accessSecret());
    this.systemAccessExpirationMs = jwtProperties.system().accessExpirationMs();
    this.systemRefreshKey = toSecretKey(jwtProperties.system().refreshSecret());
    this.systemRefreshExpirationMs = jwtProperties.system().refreshExpirationMs();

    this.userAccessKey = toSecretKey(jwtProperties.user().accessSecret());
    this.userAccessExpirationMs = jwtProperties.user().accessExpirationMs();
    this.userRefreshKey = toSecretKey(jwtProperties.user().refreshSecret());
    this.userRefreshExpirationMs = jwtProperties.user().refreshExpirationMs();
  }

  public String generateSystemAccessToken(UUID uuid) {
    return generateSystemAccessToken(uuid, Map.of());
  }

  public String generateSystemAccessToken(UUID uuid, Map<String, Object> extraClaims) {
    return buildToken(
        uuid, extraClaims, systemAccessExpirationMs, ACCESS_TOKEN_TYPE, systemAccessKey);
  }

  public String generateSystemRefreshToken(UUID uuid) {
    return buildToken(
        uuid, Map.of(), systemRefreshExpirationMs, REFRESH_TOKEN_TYPE, systemRefreshKey);
  }

  public String generateUserAccessToken(UUID uuid) {
    return generateUserAccessToken(uuid, Map.of());
  }

  public String generateUserAccessToken(UUID uuid, Map<String, Object> extraClaims) {
    return buildToken(uuid, extraClaims, userAccessExpirationMs, ACCESS_TOKEN_TYPE, userAccessKey);
  }

  public String generateUserRefreshToken(UUID uuid) {
    return buildToken(uuid, Map.of(), userRefreshExpirationMs, REFRESH_TOKEN_TYPE, userRefreshKey);
  }

  public UUID extractSystemAccessUuid(String token) {
    return extractUuid(token, systemAccessKey);
  }

  public UUID extractSystemRefreshUuid(String token) {
    return extractUuid(token, systemRefreshKey);
  }

  public UUID extractUserAccessUuid(String token) {
    return extractUuid(token, userAccessKey);
  }

  public UUID extractUserRefreshUuid(String token) {
    return extractUuid(token, userRefreshKey);
  }

  public boolean isSystemAccessTokenValid(String token, UUID uuid) {
    return isTokenValid(token, uuid, ACCESS_TOKEN_TYPE, systemAccessKey);
  }

  public boolean isSystemRefreshTokenValid(String token, UUID uuid) {
    return isTokenValid(token, uuid, REFRESH_TOKEN_TYPE, systemRefreshKey);
  }

  public boolean isUserAccessTokenValid(String token, UUID uuid) {
    return isTokenValid(token, uuid, ACCESS_TOKEN_TYPE, userAccessKey);
  }

  public boolean isUserRefreshTokenValid(String token, UUID uuid) {
    return isTokenValid(token, uuid, REFRESH_TOKEN_TYPE, userRefreshKey);
  }

  private UUID extractUuid(String token, SecretKey signingKey) {
    return UUID.fromString(extractClaim(token, Claims::getSubject, signingKey));
  }

  private String extractTokenType(String token, SecretKey signingKey) {
    return extractClaim(token, claims -> claims.get(TOKEN_TYPE_CLAIM, String.class), signingKey);
  }

  private Date extractExpiration(String token, SecretKey signingKey) {
    return extractClaim(token, Claims::getExpiration, signingKey);
  }

  private <T> T extractClaim(
      String token, Function<Claims, T> claimsResolver, SecretKey signingKey) {
    Claims claims = extractAllClaims(token, signingKey);
    return claimsResolver.apply(claims);
  }

  private boolean isTokenValid(
      String token, UUID uuid, String expectedTokenType, SecretKey signingKey) {
    UUID extractedUuid = extractUuid(token, signingKey);
    return expectedTokenType.equals(extractTokenType(token, signingKey))
        && extractedUuid.equals(uuid)
        && !isTokenExpired(token, signingKey);
  }

  private boolean isTokenExpired(String token, SecretKey signingKey) {
    return extractExpiration(token, signingKey).before(new Date());
  }

  private String buildToken(
      UUID uuid,
      Map<String, Object> extraClaims,
      long expirationMs,
      String tokenType,
      SecretKey signingKey) {
    Map<String, Object> claims = new HashMap<>(extraClaims);
    claims.put(TOKEN_TYPE_CLAIM, tokenType);

    long now = System.currentTimeMillis();
    return Jwts.builder()
        .claims(claims)
        .subject(uuid.toString())
        .issuedAt(new Date(now))
        .expiration(new Date(now + expirationMs))
        .signWith(signingKey)
        .compact();
  }

  private Claims extractAllClaims(String token, SecretKey signingKey) {
    return Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
  }

  private SecretKey toSecretKey(String secret) {
    return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
  }
}

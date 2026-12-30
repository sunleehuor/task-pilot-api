package com.company.ecommerce.modules.systemauth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "JWT tokens returned after successful login")
public record SystemUserLoginResponseDto(
    @Schema(description = "JWT access token") String accessToken,
    @Schema(description = "JWT refresh token") String refreshToken,
    @Schema(description = "Refresh token expiration in milliseconds", example = "604800000")
        long expiredIn,
    @JsonProperty("system_user_jwt_from_server")
        @Schema(description = "Whether JWT tokens are set as HttpOnly cookies by the server")
        Boolean systemUserJwtFromServer) {

  public SystemUserLoginResponseDto(String accessToken, String refreshToken, long expiredIn) {
    this(accessToken, refreshToken, expiredIn, null);
  }
}

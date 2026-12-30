package com.company.ecommerce.modules.enduser.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for changing the authenticated end user's password")
public record EndUserChangePasswordRequestDto(
    @Schema(description = "Current user password", example = "123456")
        @NotBlank(message = "{validation.password.required}")
        String oldPassword,
    @Schema(description = "New user password", example = "newSecret123")
        @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        String newPassword) {}

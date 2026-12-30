package com.company.ecommerce.modules.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for changing a user's password")
public record UserChangePasswordRequestDto(
    @Schema(description = "New user password", example = "newSecret123")
        @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        String password) {}

package com.company.ecommerce.modules.systemuser.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for changing a system user's password")
public record SystemUserChangePasswordRequestDto(
    @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        @Schema(description = "New password (min 6 characters)", example = "newSecret123")
        String password) {}

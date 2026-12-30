package com.company.ecommerce.modules.systemauth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for system user login")
public record SystemUserLoginRequestDto(
    @Schema(description = "System username", example = "superadmin")
        @NotBlank(message = "{validation.username.required}")
        @Size(min = 3, max = 30, message = "{validation.username.size}")
        String username,
    @Schema(description = "System user password", example = "123456")
        @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        //        @Pattern(
        //            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!]).+$",
        //            message = "Password must contain uppercase, lowercase, number and special
        // character")
        String password) {}

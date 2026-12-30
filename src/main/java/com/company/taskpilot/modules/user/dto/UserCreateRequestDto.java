package com.company.taskpilot.modules.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@Schema(description = "Request payload for creating a user")
public record UserCreateRequestDto(
    @Schema(description = "User email address", example = "user@example.com")
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        @Size(max = 255, message = "{validation.email.size}")
        String email,
    @Schema(description = "User password", example = "123456")
        @NotBlank(message = "{validation.password.required}")
        @Size(min = 6, message = "{validation.password.min}")
        String password,
    @Schema(description = "User display name", example = "John Doe", nullable = true)
        @Size(min = 3, max = 50, message = "{validation.name.size}")
        String name,
    @Schema(description = "Date of birth (YYYY-MM-DD)", example = "1998-05-15", nullable = true)
        @Past(message = "{validation.dob.past}")
        LocalDate dob) {}

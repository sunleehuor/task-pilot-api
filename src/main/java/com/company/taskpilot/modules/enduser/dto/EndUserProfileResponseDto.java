package com.company.taskpilot.modules.enduser.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Response payload representing the authenticated end user profile")
public record EndUserProfileResponseDto(
    @Schema(description = "Public user UUID") UUID uuid,
    @Schema(description = "Phone country code", example = "855") String phoneCode,
    @Schema(description = "Phone number", example = "12345678") String phoneNumber,
    @Schema(description = "User display name", example = "John Doe", nullable = true) String name,
    @Schema(description = "Date of birth", example = "1998-05-15", nullable = true) LocalDate dob,
    @Schema(description = "Whether the user account is enabled", example = "true") boolean enabled,
    @Schema(description = "Creation timestamp") Instant createdAt,
    @Schema(description = "Last update timestamp") Instant updatedAt) {}

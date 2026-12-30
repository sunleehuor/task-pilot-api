package com.company.taskpilot.modules.enduser.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@Schema(description = "Request payload for updating the authenticated end user's profile")
public record EndUserUpdateProfileRequestDto(
    @Schema(description = "User display name", example = "John Doe", nullable = true)
        @Size(min = 3, max = 50, message = "{validation.name.size}")
        String name,
    @Schema(description = "Date of birth (YYYY-MM-DD)", example = "1998-05-15", nullable = true)
        @Past(message = "{validation.dob.past}")
        LocalDate dob) {}

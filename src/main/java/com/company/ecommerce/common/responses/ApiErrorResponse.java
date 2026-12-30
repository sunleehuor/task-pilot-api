package com.company.ecommerce.common.responses;

import java.time.Instant;
import org.springframework.http.HttpStatus;

public record ApiErrorResponse(
    boolean success, int status, String error, String message, String path, Instant timestamp) {

  public static ApiErrorResponse of(HttpStatus status, String message, String path) {
    return new ApiErrorResponse(
        false,
        status.value(),
        status.getReasonPhrase().toUpperCase().replace(" ", "_"),
        message,
        path,
        Instant.now());
  }
}

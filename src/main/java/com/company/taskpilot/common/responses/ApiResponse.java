package com.company.taskpilot.common.responses;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;

/**
 * Standard API success response wrapper supporting generic data and optional pagination metadata.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
    boolean success, int status, String message, T data, PaginationMeta meta, Instant timestamp) {

  public static <T> ApiResponse<T> of(HttpStatus status, String message, T data) {
    return of(status.value(), message, data, null);
  }

  public static <T> ApiResponse<T> of(int status, String message, T data) {
    return of(status, message, data, null);
  }

  public static <T> ApiResponse<T> of(
      HttpStatus status, String message, T data, PaginationMeta meta) {
    return of(status.value(), message, data, meta);
  }

  public static <T> ApiResponse<T> of(int status, String message, T data, PaginationMeta meta) {
    return new ApiResponse<>(true, status, message, data, meta, Instant.now());
  }

  public static <T> ApiResponse<T> ok(T data) {
    return of(HttpStatus.OK, "Success", data, null);
  }

  public static <T> ApiResponse<T> ok(String message, T data) {
    return of(HttpStatus.OK, message, data, null);
  }

  public static <T> ApiResponse<T> ok(String message, T data, PaginationMeta meta) {
    return of(HttpStatus.OK, message, data, meta);
  }

  public static <T> ApiResponse<T> created(String message, T data) {
    return of(HttpStatus.CREATED, message, data, null);
  }

  public static <T> ApiResponse<List<T>> fromPage(HttpStatus status, String message, Page<T> page) {
    return of(status, message, page.getContent(), PaginationMeta.from(page));
  }

  public static <T> ApiResponse<List<T>> fromPage(String message, Page<T> page) {
    return fromPage(HttpStatus.OK, message, page);
  }

  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record PaginationMeta(
      int currentPageIndex, Integer pageSize, int totalPage, long totalItem) {

    public static PaginationMeta of(int currentPageIndex, int totalPage, long totalItem) {
      return new PaginationMeta(currentPageIndex, null, totalPage, totalItem);
    }

    public static PaginationMeta of(
        int currentPageIndex, int pageSize, int totalPage, long totalItem) {
      return new PaginationMeta(currentPageIndex, pageSize, totalPage, totalItem);
    }

    public static PaginationMeta from(Page<?> page) {
      return new PaginationMeta(
          page.getNumber(), page.getSize(), page.getTotalPages(), page.getTotalElements());
    }
  }
}

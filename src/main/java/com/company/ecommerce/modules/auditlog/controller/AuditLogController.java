package com.company.ecommerce.modules.auditlog.controller;

import com.company.ecommerce.common.responses.ApiErrorResponse;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.auditlog.dto.AuditLogFilterRequest;
import com.company.ecommerce.modules.auditlog.dto.AuditLogResponseDto;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only REST API for querying enterprise audit logs.
 *
 * <p>Update and delete endpoints are intentionally omitted to enforce append-only immutability.
 */
@Validated
@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@Tag(name = "Audit Logs", description = "Read-only endpoints for querying business audit logs")
public class AuditLogController {

  private final AuditLogService auditLogService;

  @GetMapping
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Audit Log:READ')")
  @Operation(
      summary = "List audit logs",
      description = "Retrieves a paginated, filtered list of sanitized audit logs.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Audit logs retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid filter parameters",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "403",
        description = "Insufficient permissions",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<List<AuditLogResponseDto>> list(
      @Valid @ParameterObject AuditLogFilterRequest filter,
      @ParameterObject
          @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
          Pageable pageable) {
    return auditLogService.listAuditLogs(filter, pageable);
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Audit Log:READ')")
  @Operation(summary = "Get audit log", description = "Retrieves a single audit log by its UUID.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Audit log retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Audit log not found",
        content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
  })
  public ApiResponse<AuditLogResponseDto> getById(@PathVariable UUID id) {
    return auditLogService.getAuditLogById(id);
  }

  @GetMapping("/entity/{entityType}/{entityId}")
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('Audit Log:READ')")
  @Operation(
      summary = "Get entity audit history",
      description = "Retrieves paginated audit logs for a specific entity type and identifier.")
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Entity audit logs retrieved successfully")
  })
  public ApiResponse<List<AuditLogResponseDto>> getByEntity(
      @PathVariable @NotBlank @Size(max = 100) String entityType,
      @PathVariable @NotBlank @Size(max = 128) String entityId,
      @RequestParam(required = false) UUID tenantId,
      @ParameterObject
          @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
          Pageable pageable) {
    return auditLogService.getAuditLogsByEntity(entityType, entityId, tenantId, pageable);
  }
}

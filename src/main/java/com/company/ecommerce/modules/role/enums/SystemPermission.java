package com.company.ecommerce.modules.role.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Defines all system permissions managed by {@code PermissionSeeder}. Add or modify entries here to
 * synchronize permissions on startup.
 */
@Getter
@RequiredArgsConstructor
public enum SystemPermission {
  USER_READ("User", "READ"),
  USER_WRITE("User", "WRITE"),
  USER_EDIT("User", "EDIT"),
  USER_DELETE("User", "DELETE"),

  ROLE_READ("Role", "READ"),
  ROLE_WRITE("Role", "WRITE"),
  ROLE_EDIT("Role", "EDIT"),
  ROLE_DELETE("Role", "DELETE"),
  ROLE_ASSIGN_PERMISSION("Role", "ASSIGN_PERMISSION"),

  PERMISSION_READ("Permission", "READ"),

  SYSTEM_USER_READ("System User", "READ"),
  SYSTEM_USER_WRITE("System User", "WRITE"),
  SYSTEM_USER_EDIT("System User", "EDIT"),
  SYSTEM_USER_DELETE("System User", "DELETE"),

  AUDIT_LOG_READ("Audit Log", "READ");

  private final String resource;
  private final String action;

  public String getValue() {
    return resource + ":" + action;
  }
}

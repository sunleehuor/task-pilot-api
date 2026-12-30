package com.company.taskpilot.modules.auditlog.enums;

/** Standard audited business and security actions. */
public enum AuditAction {
  CREATE,
  UPDATE,
  DELETE,
  LOGIN,
  LOGIN_FAILED,
  LOGOUT,
  TOKEN_REFRESH,
  REGISTER,
  APPROVE,
  REJECT,
  ENABLE,
  DISABLE,
  PASSWORD_CHANGE,
  ASSIGN_PERMISSIONS,
  ACCESS_DENIED
}

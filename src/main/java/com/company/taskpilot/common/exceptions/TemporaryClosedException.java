package com.company.taskpilot.common.exceptions;

/**
 * Exception thrown when an endpoint or feature annotated with {@code @Temporary} is temporarily
 * closed.
 */
public class TemporaryClosedException extends RuntimeException {

  public TemporaryClosedException(String message) {
    super(message);
  }
}

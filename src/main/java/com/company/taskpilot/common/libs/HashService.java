package com.company.taskpilot.common.libs;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class HashService {

  private final PasswordEncoder passwordEncoder;

  public String hash(String value) {
    return passwordEncoder.encode(value);
  }

  public boolean verify(String raw, String hashed) {
    return passwordEncoder.matches(raw, hashed);
  }
}

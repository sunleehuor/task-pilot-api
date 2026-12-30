package com.company.taskpilot.modules.auth.mapper;

import com.company.taskpilot.modules.auth.dto.AuthProfileResponseDto;
import com.company.taskpilot.modules.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

  public User toEmailEntity(String email, String encodedPassword, String name) {
    User user = new User();
    user.setEmail(email);
    user.setName(name);
    user.setPassword(encodedPassword);
    user.setEnabled(true);
    return user;
  }

  public AuthProfileResponseDto toProfileResponseDto(User user) {
    if (user == null) {
      return null;
    }
    return new AuthProfileResponseDto(
        user.getUuid(),
        user.getEmail(),
        user.getName(),
        user.getDob(),
        user.isEnabled(),
        user.getCreatedAt(),
        user.getUpdatedAt());
  }
}

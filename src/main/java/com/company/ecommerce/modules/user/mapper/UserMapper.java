package com.company.ecommerce.modules.user.mapper;

import com.company.ecommerce.modules.user.dto.UserResponseDto;
import com.company.ecommerce.modules.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

  public UserResponseDto toResponseDto(User user) {
    if (user == null) {
      return null;
    }
    return new UserResponseDto(
        user.getUuid(),
        user.getPhoneCode(),
        user.getPhoneNumber(),
        user.getName(),
        user.getDob(),
        user.isEnabled(),
        user.getCreatedAt(),
        user.getUpdatedAt());
  }
}

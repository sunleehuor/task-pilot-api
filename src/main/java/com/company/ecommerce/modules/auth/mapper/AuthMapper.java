package com.company.ecommerce.modules.auth.mapper;

import com.company.ecommerce.modules.auth.dto.AuthProfileResponseDto;
import com.company.ecommerce.modules.auth.dto.AuthRegisterRequestDto;
import com.company.ecommerce.modules.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

  public User toEntity(AuthRegisterRequestDto payload, String encodedPassword) {
    if (payload == null) {
      return null;
    }
    User user = new User();
    user.setPhoneCode(payload.phoneCode());
    user.setPhoneNumber(payload.phoneNumber());
    user.setName(payload.name());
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
        user.getPhoneCode(),
        user.getPhoneNumber(),
        user.getName(),
        user.getDob(),
        user.isEnabled(),
        user.getCreatedAt(),
        user.getUpdatedAt());
  }
}

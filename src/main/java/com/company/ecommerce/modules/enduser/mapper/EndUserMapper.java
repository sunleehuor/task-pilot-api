package com.company.ecommerce.modules.enduser.mapper;

import com.company.ecommerce.modules.enduser.dto.EndUserProfileResponseDto;
import com.company.ecommerce.modules.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class EndUserMapper {

  public EndUserProfileResponseDto toProfileResponseDto(User user) {
    if (user == null) {
      return null;
    }
    return new EndUserProfileResponseDto(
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

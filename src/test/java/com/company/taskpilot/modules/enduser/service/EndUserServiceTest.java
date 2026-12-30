package com.company.taskpilot.modules.enduser.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.taskpilot.common.exceptions.BusinessException;
import com.company.taskpilot.common.exceptions.ResourceNotFoundException;
import com.company.taskpilot.common.libs.HashService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import com.company.taskpilot.modules.enduser.dto.EndUserChangePasswordRequestDto;
import com.company.taskpilot.modules.enduser.dto.EndUserProfileResponseDto;
import com.company.taskpilot.modules.enduser.dto.EndUserUpdateProfileRequestDto;
import com.company.taskpilot.modules.enduser.mapper.EndUserMapper;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EndUserServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private HashService hashService;
  @Mock private MessageService messageService;
  @Mock private AuditLogService auditLogService;

  private EndUserService endUserService;

  @BeforeEach
  void setUp() {
    endUserService =
        new EndUserService(
            userRepository, hashService, new EndUserMapper(), messageService, auditLogService);
  }

  @Test
  void changePassword_whenValid_hashesAndSavesNewPassword() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, true);
    EndUserChangePasswordRequestDto request =
        new EndUserChangePasswordRequestDto("oldPass123", "newPass123");

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(hashService.verify("oldPass123", "hashed-password")).thenReturn(true);
    when(hashService.hash("newPass123")).thenReturn("new-hashed-password");
    when(messageService.get("user.passwordChanged"))
        .thenReturn("User password changed successfully");

    ApiResponse<Void> response = endUserService.changePassword(uuid, request);

    verify(userRepository).save(user);
    assertThat(user.getPassword()).isEqualTo("new-hashed-password");
    assertThat(response.status()).isEqualTo(200);
    assertThat(response.message()).isEqualTo("User password changed successfully");
    assertThat(response.data()).isNull();
  }

  @Test
  void changePassword_whenOldPasswordIncorrect_throwsBusinessException() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, true);
    EndUserChangePasswordRequestDto request =
        new EndUserChangePasswordRequestDto("wrongPass", "newPass123");

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(hashService.verify("wrongPass", "hashed-password")).thenReturn(false);
    when(messageService.get("auth.incorrectOldPassword")).thenReturn("Old password is incorrect");

    assertThatThrownBy(() -> endUserService.changePassword(uuid, request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("Old password is incorrect");
  }

  @Test
  void changePassword_whenUserNotFound_throwsResourceNotFoundException() {
    UUID uuid = UUID.randomUUID();
    EndUserChangePasswordRequestDto request =
        new EndUserChangePasswordRequestDto("oldPass123", "newPass123");

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.empty());
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> endUserService.changePassword(uuid, request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  @Test
  void changePassword_whenUserDisabled_throwsResourceNotFoundException() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, false);
    EndUserChangePasswordRequestDto request =
        new EndUserChangePasswordRequestDto("oldPass123", "newPass123");

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> endUserService.changePassword(uuid, request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  @Test
  void changePassword_whenUuidNull_throwsResourceNotFoundException() {
    EndUserChangePasswordRequestDto request =
        new EndUserChangePasswordRequestDto("oldPass123", "newPass123");
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> endUserService.changePassword(null, request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  @Test
  void updateProfile_whenValid_updatesNameAndDobAndReturnsProfile() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, true);
    LocalDate newDob = LocalDate.of(1998, 5, 15);
    EndUserUpdateProfileRequestDto request = new EndUserUpdateProfileRequestDto("Jane Doe", newDob);

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    when(messageService.get("user.updated")).thenReturn("User updated successfully");

    ApiResponse<EndUserProfileResponseDto> response = endUserService.updateProfile(uuid, request);

    verify(userRepository).save(user);
    assertThat(user.getName()).isEqualTo("Jane Doe");
    assertThat(user.getDob()).isEqualTo(newDob);
    assertThat(response.status()).isEqualTo(200);
    assertThat(response.message()).isEqualTo("User updated successfully");
    assertThat(response.data().uuid()).isEqualTo(uuid);
    assertThat(response.data().name()).isEqualTo("Jane Doe");
    assertThat(response.data().dob()).isEqualTo(newDob);
  }

  @Test
  void updateProfile_withNullFields_clearsNameAndDob() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, true);
    user.setDob(LocalDate.of(1995, 1, 1));
    EndUserUpdateProfileRequestDto request = new EndUserUpdateProfileRequestDto(null, null);

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    when(messageService.get("user.updated")).thenReturn("User updated successfully");

    ApiResponse<EndUserProfileResponseDto> response = endUserService.updateProfile(uuid, request);

    verify(userRepository).save(user);
    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data().name()).isNull();
    assertThat(response.data().dob()).isNull();
  }

  @Test
  void updateProfile_whenUserNotFound_throwsResourceNotFoundException() {
    UUID uuid = UUID.randomUUID();
    EndUserUpdateProfileRequestDto request =
        new EndUserUpdateProfileRequestDto("Jane Doe", LocalDate.of(1998, 5, 15));

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.empty());
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> endUserService.updateProfile(uuid, request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  @Test
  void updateProfile_whenUserDisabled_throwsResourceNotFoundException() {
    UUID uuid = UUID.randomUUID();
    User user = buildUser(uuid, false);
    EndUserUpdateProfileRequestDto request =
        new EndUserUpdateProfileRequestDto("Jane Doe", LocalDate.of(1998, 5, 15));

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(user));
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> endUserService.updateProfile(uuid, request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  @Test
  void updateProfile_whenUuidNull_throwsResourceNotFoundException() {
    EndUserUpdateProfileRequestDto request =
        new EndUserUpdateProfileRequestDto("Jane Doe", LocalDate.of(1998, 5, 15));
    when(messageService.get("user.notFound")).thenReturn("User not found");

    assertThatThrownBy(() -> endUserService.updateProfile(null, request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("User not found");
  }

  private User buildUser(UUID uuid, boolean enabled) {
    User user = new User();
    user.setId(99L);
    user.setUuid(uuid);
    user.setPhoneCode("855");
    user.setPhoneNumber("12345678");
    user.setName("John Doe");
    user.setPassword("hashed-password");
    user.setEnabled(enabled);
    user.setCreatedAt(Instant.now());
    user.setUpdatedAt(Instant.now());
    return user;
  }
}

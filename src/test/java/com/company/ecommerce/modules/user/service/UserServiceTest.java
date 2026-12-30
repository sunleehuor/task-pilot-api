package com.company.ecommerce.modules.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ecommerce.common.exceptions.BusinessException;
import com.company.ecommerce.common.exceptions.ResourceNotFoundException;
import com.company.ecommerce.common.libs.HashService;
import com.company.ecommerce.common.libs.MessageService;
import com.company.ecommerce.common.responses.ApiResponse;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import com.company.ecommerce.modules.user.dto.UserChangePasswordRequestDto;
import com.company.ecommerce.modules.user.dto.UserCreateRequestDto;
import com.company.ecommerce.modules.user.dto.UserResponseDto;
import com.company.ecommerce.modules.user.dto.UserUpdateRequestDto;
import com.company.ecommerce.modules.user.entity.User;
import com.company.ecommerce.modules.user.mapper.UserMapper;
import com.company.ecommerce.modules.user.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private HashService hashService;
  @Mock private MessageService messageService;
  @Mock private AuditLogService auditLogService;

  private UserService userService;

  @BeforeEach
  void setUp() {
    userService =
        new UserService(
            userRepository, new UserMapper(), hashService, messageService, auditLogService);
  }

  @Test
  void createUser_hashesPasswordAndReturnsCreatedResponse() {
    UserCreateRequestDto request =
        new UserCreateRequestDto(
            "855", "12345678", "secret123", "John Doe", LocalDate.of(1998, 5, 15));
    UUID uuid = UUID.randomUUID();
    when(userRepository.existsByPhoneCodeAndPhoneNumber("855", "12345678")).thenReturn(false);
    when(hashService.hash("secret123")).thenReturn("hashed-pw");
    when(messageService.get("user.created")).thenReturn("User created successfully");
    when(userRepository.save(any(User.class)))
        .thenAnswer(
            invocation -> {
              User u = invocation.getArgument(0);
              u.setId(1L);
              u.setUuid(uuid);
              u.setCreatedAt(Instant.now());
              u.setUpdatedAt(Instant.now());
              return u;
            });

    ApiResponse<UserResponseDto> response = userService.createUser(request);

    assertThat(response.status()).isEqualTo(201);
    assertThat(response.data().uuid()).isEqualTo(uuid);
    assertThat(response.data().phoneCode()).isEqualTo("855");
    assertThat(response.data().phoneNumber()).isEqualTo("12345678");
    assertThat(response.data().name()).isEqualTo("John Doe");
    assertThat(response.data().enabled()).isTrue();
    verify(hashService).hash("secret123");
  }

  @Test
  void createUser_whenPhoneExists_throwsBusinessException() {
    UserCreateRequestDto request =
        new UserCreateRequestDto("855", "12345678", "secret123", null, null);
    when(userRepository.existsByPhoneCodeAndPhoneNumber("855", "12345678")).thenReturn(true);

    assertThatThrownBy(() -> userService.createUser(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage("user.phoneAlreadyExists");
  }

  @Test
  void updateUser_updatesFieldsWhenUnique() {
    UUID uuid = UUID.randomUUID();
    User existing = buildUser(uuid, "855", "12345678", true);
    UserUpdateRequestDto request =
        new UserUpdateRequestDto("855", "87654321", "Jane Doe", LocalDate.of(2000, 1, 2));

    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(existing));
    when(userRepository.existsByPhoneCodeAndPhoneNumberAndUuidNot("855", "87654321", uuid))
        .thenReturn(false);
    when(userRepository.save(existing)).thenReturn(existing);
    when(messageService.get("user.updated")).thenReturn("User updated successfully");

    ApiResponse<UserResponseDto> response = userService.updateUser(uuid, request);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data().phoneNumber()).isEqualTo("87654321");
    assertThat(response.data().name()).isEqualTo("Jane Doe");
    assertThat(response.data().dob()).isEqualTo(LocalDate.of(2000, 1, 2));
  }

  @Test
  void changePassword_hashesNewPassword() {
    UUID uuid = UUID.randomUUID();
    User existing = buildUser(uuid, "855", "12345678", true);
    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(existing));
    when(hashService.hash("newPass123")).thenReturn("new-hash");
    when(messageService.get("user.passwordChanged")).thenReturn("Password changed");

    ApiResponse<Void> response =
        userService.changePassword(uuid, new UserChangePasswordRequestDto("newPass123"));

    assertThat(response.status()).isEqualTo(200);
    assertThat(existing.getPassword()).isEqualTo("new-hash");
    verify(userRepository).save(existing);
  }

  @Test
  void disableAndEnableUser_togglesEnabledFlag() {
    UUID uuid = UUID.randomUUID();
    User existing = buildUser(uuid, "855", "12345678", true);
    when(userRepository.findByUuid(uuid)).thenReturn(Optional.of(existing));
    when(userRepository.save(existing)).thenReturn(existing);
    when(messageService.get("user.disabled")).thenReturn("Disabled");
    when(messageService.get("user.enabled")).thenReturn("Enabled");

    ApiResponse<UserResponseDto> disabled = userService.disableUser(uuid);
    assertThat(disabled.data().enabled()).isFalse();

    ApiResponse<UserResponseDto> enabled = userService.enableUser(uuid);
    assertThat(enabled.data().enabled()).isTrue();
  }

  @Test
  void listUsers_returnsPaginatedResponse() {
    UUID uuid = UUID.randomUUID();
    Pageable pageable = PageRequest.of(0, 10);
    Page<User> page =
        new PageImpl<>(List.of(buildUser(uuid, "855", "12345678", true)), pageable, 1);
    when(userRepository.findAll(pageable)).thenReturn(page);
    when(messageService.get("user.listed")).thenReturn("Listed");

    ApiResponse<List<UserResponseDto>> response = userService.listUsers(pageable);

    assertThat(response.status()).isEqualTo(200);
    assertThat(response.data()).hasSize(1);
    assertThat(response.meta().totalItem()).isEqualTo(1L);
  }

  @Test
  void getUserByUuid_whenMissing_throwsResourceNotFound() {
    UUID uuid = UUID.randomUUID();
    when(userRepository.findByUuid(uuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> userService.getUserByUuid(uuid))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("user.notFound");
  }

  private User buildUser(UUID uuid, String phoneCode, String phoneNumber, boolean enabled) {
    User user = new User();
    user.setId(1L);
    user.setUuid(uuid);
    user.setPhoneCode(phoneCode);
    user.setPhoneNumber(phoneNumber);
    user.setPassword("hashed");
    user.setEnabled(enabled);
    user.setCreatedAt(Instant.now());
    user.setUpdatedAt(Instant.now());
    return user;
  }
}

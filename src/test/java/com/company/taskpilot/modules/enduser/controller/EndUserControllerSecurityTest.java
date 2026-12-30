package com.company.taskpilot.modules.enduser.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.taskpilot.common.libs.JwtService;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.responses.ApiErrorResponseWriter;
import com.company.taskpilot.common.responses.ApiResponse;
import com.company.taskpilot.configurations.SecurityConfig;
import com.company.taskpilot.modules.enduser.dto.EndUserProfileResponseDto;
import com.company.taskpilot.modules.enduser.service.EndUserService;
import com.company.taskpilot.modules.systemuser.entity.SystemUser;
import com.company.taskpilot.modules.systemuser.repository.SystemUserRepository;
import com.company.taskpilot.modules.user.entity.User;
import com.company.taskpilot.modules.user.repository.UserRepository;
import com.company.taskpilot.security.filters.JwtAuthenticationFilter;
import com.company.taskpilot.security.handlers.ApiAccessDeniedHandler;
import com.company.taskpilot.security.handlers.ApiAuthenticationEntryPoint;
import com.company.taskpilot.security.matchers.PublicEndpointRequestMatcher;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = EndUserController.class)
@Import({
  SecurityConfig.class,
  PublicEndpointRequestMatcher.class,
  JwtAuthenticationFilter.class,
  JwtService.class,
  ApiAuthenticationEntryPoint.class,
  ApiAccessDeniedHandler.class,
  ApiErrorResponseWriter.class
})
@TestPropertySource(
    properties = {
      "jwt.system.access-secret=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      "jwt.system.access-expiration-ms=60000",
      "jwt.system.refresh-secret=fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210",
      "jwt.system.refresh-expiration-ms=120000",
      "jwt.user.access-secret=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "jwt.user.access-expiration-ms=60000",
      "jwt.user.refresh-secret=bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
      "jwt.user.refresh-expiration-ms=120000"
    })
class EndUserControllerSecurityTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtService jwtService;

  @MockitoBean private EndUserService endUserService;
  @MockitoBean private SystemUserRepository systemUserRepository;
  @MockitoBean private UserRepository userRepository;
  @MockitoBean private MessageService messageService;

  @Test
  void changePassword_withValidUserAccessToken_returnsOk() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = buildUser(userUuid, true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));
    when(endUserService.changePassword(eq(userUuid), any()))
        .thenReturn(ApiResponse.ok("User password changed successfully", null));

    String token = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(
            patch("/api/v1/end-user/password")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "oldPassword": "oldSecret123",
                      "newPassword": "newSecret123"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("User password changed successfully"));
  }

  @Test
  void changePassword_withoutToken_returnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            patch("/api/v1/end-user/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "oldPassword": "oldSecret123",
                      "newPassword": "newSecret123"
                    }
                    """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void changePassword_withSystemAccessToken_returnsUnauthorized() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));

    String systemAccessToken = jwtService.generateSystemAccessToken(systemUserUuid);

    mockMvc
        .perform(
            patch("/api/v1/end-user/password")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + systemAccessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "oldPassword": "oldSecret123",
                      "newPassword": "newSecret123"
                    }
                    """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void changePassword_withShortNewPassword_returnsBadRequest() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = buildUser(userUuid, true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    String token = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(
            patch("/api/v1/end-user/password")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "oldPassword": "oldSecret123",
                      "newPassword": "123"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  void updateProfile_withValidUserAccessToken_returnsUpdatedProfileWithoutIdOrPassword()
      throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = buildUser(userUuid, true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    LocalDate dob = LocalDate.of(1998, 5, 15);
    EndUserProfileResponseDto profileDto =
        new EndUserProfileResponseDto(
            userUuid, "855", "12345678", "Jane Doe", dob, true, Instant.now(), Instant.now());
    when(endUserService.updateProfile(eq(userUuid), any()))
        .thenReturn(ApiResponse.ok("User updated successfully", profileDto));

    String token = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(
            put("/api/v1/end-user/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": "Jane Doe",
                      "dob": "1998-05-15"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("User updated successfully"))
        .andExpect(jsonPath("$.data.uuid").value(userUuid.toString()))
        .andExpect(jsonPath("$.data.name").value("Jane Doe"))
        .andExpect(jsonPath("$.data.dob").value("1998-05-15"))
        .andExpect(jsonPath("$.data.password").doesNotExist())
        .andExpect(jsonPath("$.data.id").doesNotExist());
  }

  @Test
  void updateProfile_withNullableFields_returnsOk() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = buildUser(userUuid, true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    EndUserProfileResponseDto profileDto =
        new EndUserProfileResponseDto(
            userUuid, "855", "12345678", null, null, true, Instant.now(), Instant.now());
    when(endUserService.updateProfile(eq(userUuid), any()))
        .thenReturn(ApiResponse.ok("User updated successfully", profileDto));

    String token = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(
            put("/api/v1/end-user/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
  }

  @Test
  void updateProfile_withoutToken_returnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            put("/api/v1/end-user/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": "Jane Doe",
                      "dob": "1998-05-15"
                    }
                    """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void updateProfile_withSystemAccessToken_returnsUnauthorized() throws Exception {
    UUID systemUserUuid = UUID.randomUUID();
    SystemUser systemUser = new SystemUser();
    systemUser.setUuid(systemUserUuid);
    systemUser.setUsername("superadmin");
    systemUser.setEnabled(true);
    when(systemUserRepository.findByUuid(systemUserUuid)).thenReturn(Optional.of(systemUser));

    String systemAccessToken = jwtService.generateSystemAccessToken(systemUserUuid);

    mockMvc
        .perform(
            put("/api/v1/end-user/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + systemAccessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": "Jane Doe",
                      "dob": "1998-05-15"
                    }
                    """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void updateProfile_withShortName_returnsBadRequest() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = buildUser(userUuid, true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    String token = jwtService.generateUserAccessToken(userUuid);

    mockMvc
        .perform(
            put("/api/v1/end-user/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": "ab"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  void updateProfile_withTooLongName_returnsBadRequest() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = buildUser(userUuid, true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    String token = jwtService.generateUserAccessToken(userUuid);
    String longName = "a".repeat(51);

    mockMvc
        .perform(
            put("/api/v1/end-user/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": "%s"
                    }
                    """
                        .formatted(longName)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void updateProfile_withFutureDob_returnsBadRequest() throws Exception {
    UUID userUuid = UUID.randomUUID();
    User user = buildUser(userUuid, true);
    when(userRepository.findByUuid(userUuid)).thenReturn(Optional.of(user));

    String token = jwtService.generateUserAccessToken(userUuid);
    LocalDate futureDate = LocalDate.now().plusDays(1);

    mockMvc
        .perform(
            put("/api/v1/end-user/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "dob": "%s"
                    }
                    """
                        .formatted(futureDate)))
        .andExpect(status().isBadRequest());
  }

  private User buildUser(UUID uuid, boolean enabled) {
    User user = new User();
    user.setId(1L);
    user.setUuid(uuid);
    user.setPhoneCode("855");
    user.setPhoneNumber("12345678");
    user.setPassword("secret-hash");
    user.setEnabled(enabled);
    return user;
  }
}

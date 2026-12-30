package com.company.taskpilot.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.taskpilot.modules.auth.service.EmailOtpService.PendingEmailRegistration;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class EmailOtpServiceTest {

  @Mock private RedisTemplate<String, Object> redisTemplate;
  @Mock private ValueOperations<String, Object> valueOperations;

  private EmailOtpService emailOtpService;

  @BeforeEach
  void setUp() {
    emailOtpService = new EmailOtpService(redisTemplate);
  }

  @Test
  void generateOtp_returnsSixDigitNumericCode() {
    for (int i = 0; i < 50; i++) {
      String otp = emailOtpService.generateOtp();
      assertThat(otp).matches("^[0-9]{6}$");
    }
  }

  @Test
  void saveAndGetPendingRegistration_storesInRedisWith60SecondTtl() {
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);

    emailOtpService.savePendingRegistration("User@Example.com", "hashed", "Alice", "123456");

    @SuppressWarnings("unchecked")
    ArgumentCaptor<Map<String, String>> payloadCaptor = ArgumentCaptor.forClass(Map.class);
    verify(valueOperations)
        .set(
            eq("auth:otp:register:user@example.com"),
            payloadCaptor.capture(),
            eq(Duration.ofSeconds(60)));
    assertThat(payloadCaptor.getValue())
        .containsEntry("email", "user@example.com")
        .containsEntry("encodedPassword", "hashed")
        .containsEntry("name", "Alice")
        .containsEntry("otp", "123456");

    when(valueOperations.get("auth:otp:register:user@example.com"))
        .thenReturn(payloadCaptor.getValue());
    Optional<PendingEmailRegistration> result =
        emailOtpService.getPendingRegistration("USER@example.com");

    assertThat(result).isPresent();
    assertThat(result.get().email()).isEqualTo("user@example.com");
    assertThat(result.get().encodedPassword()).isEqualTo("hashed");
    assertThat(result.get().name()).isEqualTo("Alice");
    assertThat(result.get().otp()).isEqualTo("123456");
  }

  @Test
  void saveAndGetForgotPasswordOtp_storesInRedisWith60SecondTtl() {
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);

    emailOtpService.saveForgotPasswordOtp("User@Example.com", "654321");

    @SuppressWarnings("unchecked")
    ArgumentCaptor<Map<String, String>> payloadCaptor = ArgumentCaptor.forClass(Map.class);
    verify(valueOperations)
        .set(
            eq("auth:otp:forgot-password:user@example.com"),
            payloadCaptor.capture(),
            eq(Duration.ofSeconds(60)));
    assertThat(payloadCaptor.getValue()).isInstanceOf(HashMap.class).containsEntry("otp", "654321");

    when(valueOperations.get("auth:otp:forgot-password:user@example.com"))
        .thenReturn(payloadCaptor.getValue());
    assertThat(emailOtpService.getForgotPasswordOtp("user@example.com")).contains("654321");
  }
}

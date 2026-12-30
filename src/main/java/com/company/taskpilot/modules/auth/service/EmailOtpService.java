package com.company.taskpilot.modules.auth.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

/** Manages 6-digit email OTPs and pending email registrations in Redis with a 60-second TTL. */
@Service
@RequiredArgsConstructor
public class EmailOtpService {

  public static final Duration OTP_TTL = Duration.ofSeconds(60);

  private static final String REGISTER_OTP_KEY_PREFIX = "auth:otp:register:";
  private static final String FORGOT_PASSWORD_OTP_KEY_PREFIX = "auth:otp:forgot-password:";
  private static final SecureRandom SECURE_RANDOM = new SecureRandom();

  private final RedisTemplate<String, Object> redisTemplate;

  public String generateOtp() {
    int code = SECURE_RANDOM.nextInt(1_000_000);
    return String.format("%06d", code);
  }

  public String normalizeEmail(String email) {
    return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
  }

  public void savePendingRegistration(
      String email, String encodedPassword, String name, String otp) {
    String normalizedEmail = normalizeEmail(email);
    Map<String, String> payload = new HashMap<>();
    payload.put("email", normalizedEmail);
    payload.put("encodedPassword", encodedPassword);
    if (name != null) {
      payload.put("name", name);
    }
    payload.put("otp", otp);
    redisTemplate.opsForValue().set(REGISTER_OTP_KEY_PREFIX + normalizedEmail, payload, OTP_TTL);
  }

  public Optional<PendingEmailRegistration> getPendingRegistration(String email) {
    String normalizedEmail = normalizeEmail(email);
    Object raw = redisTemplate.opsForValue().get(REGISTER_OTP_KEY_PREFIX + normalizedEmail);
    return toPendingRegistration(raw);
  }

  public void deletePendingRegistration(String email) {
    redisTemplate.delete(REGISTER_OTP_KEY_PREFIX + normalizeEmail(email));
  }

  public void saveForgotPasswordOtp(String email, String otp) {
    String normalizedEmail = normalizeEmail(email);
    Map<String, String> payload = new HashMap<>();
    payload.put("otp", otp);
    redisTemplate
        .opsForValue()
        .set(FORGOT_PASSWORD_OTP_KEY_PREFIX + normalizedEmail, payload, OTP_TTL);
  }

  public Optional<String> getForgotPasswordOtp(String email) {
    String normalizedEmail = normalizeEmail(email);
    Object raw = redisTemplate.opsForValue().get(FORGOT_PASSWORD_OTP_KEY_PREFIX + normalizedEmail);
    if (raw instanceof String s) {
      return Optional.of(s);
    }
    if (raw instanceof Map<?, ?> map) {
      Object otp = map.get("otp");
      return otp != null ? Optional.of(otp.toString()) : Optional.empty();
    }
    return Optional.empty();
  }

  public void deleteForgotPasswordOtp(String email) {
    redisTemplate.delete(FORGOT_PASSWORD_OTP_KEY_PREFIX + normalizeEmail(email));
  }

  private Optional<PendingEmailRegistration> toPendingRegistration(Object raw) {
    if (raw instanceof PendingEmailRegistration pending) {
      return Optional.of(pending);
    }
    if (raw instanceof Map<?, ?> map) {
      Object email = map.get("email");
      Object encodedPassword = map.get("encodedPassword");
      Object otp = map.get("otp");
      if (email == null || encodedPassword == null || otp == null) {
        return Optional.empty();
      }
      Object name = map.get("name");
      return Optional.of(
          new PendingEmailRegistration(
              email.toString(),
              encodedPassword.toString(),
              name != null ? name.toString() : null,
              otp.toString()));
    }
    return Optional.empty();
  }

  public record PendingEmailRegistration(
      String email, String encodedPassword, String name, String otp) {}
}

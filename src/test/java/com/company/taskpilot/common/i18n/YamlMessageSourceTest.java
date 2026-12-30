package com.company.taskpilot.common.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.configurations.LocaleConfig;
import com.company.taskpilot.modules.systemauth.dto.SystemUserLoginRequestDto;
import jakarta.validation.ConstraintViolation;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class YamlMessageSourceTest {

  @AfterEach
  void clearLocale() {
    LocaleContextHolder.resetLocaleContext();
  }

  @Test
  void resolvesEnglishAndKhmerMessagesFromYaml() {
    YamlMessageSource source = new YamlMessageSource();
    MessageService messageService = new MessageService(source);

    assertEquals("Login Successful", messageService.get("login.successful", Locale.ENGLISH));
    assertEquals(
        "ការចូលបានជោគជ័យ", messageService.get("login.successful", Locale.forLanguageTag("km")));
  }

  @Test
  void resolvesUsingLocaleContextHolderAndFallsBackToKey() {
    YamlMessageSource source = new YamlMessageSource();
    MessageService messageService = new MessageService(source);

    LocaleContextHolder.setLocale(Locale.forLanguageTag("km"));
    assertEquals("ការចូលបានជោគជ័យ", messageService.get("login.successful"));
    assertEquals("missing.key", messageService.get("missing.key"));
  }

  @Test
  void translatesBeanValidationMessagesForEnglishAndKhmer() {
    LocaleConfig config = new LocaleConfig();
    try (LocalValidatorFactoryBean validator = config.getValidator(config.messageSource())) {
      validator.afterPropertiesSet();

      SystemUserLoginRequestDto invalid = new SystemUserLoginRequestDto("ab", "123");

      LocaleContextHolder.setLocale(Locale.ENGLISH);
      Set<ConstraintViolation<SystemUserLoginRequestDto>> enViolations =
          validator.validate(invalid);
      assertEquals(
          Set.of(
              "Username must be between 3 to 30 characters",
              "Password must be at least 6 characters"),
          enViolations.stream()
              .map(ConstraintViolation::getMessage)
              .collect(java.util.stream.Collectors.toSet()));

      LocaleContextHolder.setLocale(Locale.forLanguageTag("km"));
      Set<ConstraintViolation<SystemUserLoginRequestDto>> kmViolations =
          validator.validate(invalid);
      assertEquals(
          Set.of(
              "ឈ្មោះអ្នកប្រើប្រាស់ត្រូវមានចន្លោះពី 3 ដល់ 30 តួអក្សរ",
              "ពាក្យសម្ងាត់ត្រូវមានយ៉ាងតិច 6 តួអក្សរ"),
          kmViolations.stream()
              .map(ConstraintViolation::getMessage)
              .collect(java.util.stream.Collectors.toSet()));
    }
  }
}

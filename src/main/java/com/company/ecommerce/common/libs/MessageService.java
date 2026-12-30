package com.company.ecommerce.common.libs;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

/** Service for resolving localized i18n messages using the active request locale. */
@Service
@RequiredArgsConstructor
public class MessageService {

  private final MessageSource messageSource;

  public String get(String key) {
    return get(key, LocaleContextHolder.getLocale());
  }

  public String get(String key, Object... args) {
    return get(key, LocaleContextHolder.getLocale(), args);
  }

  public String get(String key, Locale locale, Object... args) {
    return messageSource.getMessage(key, args, key, locale);
  }
}

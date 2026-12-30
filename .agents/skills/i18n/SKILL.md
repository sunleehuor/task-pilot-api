---
name: i18n
description: >-
  Guide for internationalization (i18n) and localized YAML message resolution
  across en and km locales. Use when adding translated messages, updating
  LocaleConfig, or using MessageService in services and handlers.
---

# i18n Skill

Internationalization uses YAML message bundles loaded by `YamlMessageSource` and resolved per request via `Accept-Language` (`AcceptHeaderLocaleResolver`).

## Locations

- `src/main/java/com/company/ecommerce/common/i18n/YamlMessageSource.java`
- `src/main/java/com/company/ecommerce/common/libs/MessageService.java`
- `src/main/java/com/company/ecommerce/configurations/LocaleConfig.java`
- `src/main/resources/i18n/messages_en.yml` (default: `en`)
- `src/main/resources/i18n/messages_km.yml` (Khmer: `km`)

## Conventions

- **Supported Locales**: `Locale.ENGLISH` (`en`, default) and `Locale.forLanguageTag("km")` (`km`).
- **YAML Message Keys**:
  - Keep keys identical across `messages_en.yml` and `messages_km.yml` using hierarchical dot-compatible YAML keys (e.g., `login.successful`).
  - Use UTF-8 encoding for all `.yml` files.
- **Resolving Messages**:
  - Inject `MessageService` (from `com.company.ecommerce.common.libs`) and call `messageService.get("your.key")` (or `messageService.get("your.key", arg1, ...)`), which automatically uses `LocaleContextHolder.getLocale()`.
  - Never hardcode a `Locale` (such as `Locale.of("km")`) in services or controllers.
- **MessageSource Implementation**:
  - `YamlMessageSource` extends `AbstractMessageSource` because Spring's `ReloadableResourceBundleMessageSource` only loads `.properties` and `.xml` files, not `.yml`.

## Checklist

1. Add every new message key to **both** `messages_en.yml` and `messages_km.yml`.
2. Avoid hardcoded user-facing response strings when a localized key is appropriate.
3. Run `.\gradlew.bat spotlessCheck test` after editing.

package com.company.ecommerce.common.i18n;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.context.support.AbstractMessageSource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

/**
 * {@link org.springframework.context.MessageSource} implementation that loads translations from
 * YAML ({@code .yml}) files by basename and {@link Locale}.
 */
public class YamlMessageSource extends AbstractMessageSource {

  private static final String YAML_SUFFIX = ".yml";

  private final ResourceLoader resourceLoader = new DefaultResourceLoader();
  private final Map<String, Properties> cachedProperties = new ConcurrentHashMap<>();

  @Override
  protected @Nullable String resolveCodeWithoutArguments(
      @NonNull String code, @NonNull Locale locale) {
    for (String filename : candidateFilenames(locale)) {
      String message = loadProperties(filename).getProperty(code);
      if (message != null) {
        return message;
      }
    }
    return null;
  }

  @Override
  protected @Nullable MessageFormat resolveCode(@NonNull String code, @NonNull Locale locale) {
    String message = resolveCodeWithoutArguments(code, locale);
    return message != null ? createMessageFormat(message, locale) : null;
  }

  private List<String> candidateFilenames(Locale locale) {
    List<String> filenames = new ArrayList<>(3);
    String language = locale.getLanguage();
    String country = locale.getCountry();

    String basename = "classpath:i18n/messages";
    if (!language.isEmpty() && !country.isEmpty()) {
      filenames.add(basename + "_" + language + "_" + country + YAML_SUFFIX);
    }
    if (!language.isEmpty()) {
      filenames.add(basename + "_" + language + YAML_SUFFIX);
    }
    filenames.add(basename + YAML_SUFFIX);
    return filenames;
  }

  private Properties loadProperties(String location) {
    return cachedProperties.computeIfAbsent(
        location,
        path -> {
          Resource resource = resourceLoader.getResource(path);
          if (!resource.exists()) {
            return new Properties();
          }
          YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
          factory.setResources(resource);
          Properties properties = factory.getObject();
          return properties != null ? properties : new Properties();
        });
  }
}

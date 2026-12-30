package com.company.ecommerce.configurations;

import java.util.Arrays;
import java.util.Map;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Disables SpringDoc OpenAPI and Swagger UI automatically when APP_ENV (or active profile) is
 * production/prod.
 */
public class SwaggerEnvironmentPostProcessor implements EnvironmentPostProcessor {

  private static final String PROPERTY_SOURCE_NAME = "swaggerProdGuard";

  @Override
  public void postProcessEnvironment(
      @NonNull ConfigurableEnvironment environment, @NonNull SpringApplication application) {
    if (isProduction(environment)) {
      Map<String, Object> props =
          Map.of(
              "springdoc.api-docs.enabled", false,
              "springdoc.swagger-ui.enabled", false);
      environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, props));
    }
  }

  private boolean isProduction(ConfigurableEnvironment environment) {
    String appEnv = environment.getProperty("app.env", environment.getProperty("APP_ENV", ""));
    if (isProdValue(appEnv)) {
      return true;
    }
    return Arrays.stream(environment.getActiveProfiles()).anyMatch(this::isProdValue);
  }

  private boolean isProdValue(String value) {
    return "prod".equalsIgnoreCase(value) || "production".equalsIgnoreCase(value);
  }
}

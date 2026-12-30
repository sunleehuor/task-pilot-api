package com.company.ecommerce.configurations;

import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(
    name = "springdoc.swagger-ui.enabled",
    havingValue = "true",
    matchIfMissing = true)
public class OpenApiConfig {

  private static final String BEARER_AUTH = "bearerAuth";

  @Bean
  public OpenAPI ecommerceOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Ecommerce API")
                .version("v1")
                .description("REST API documentation for Ecommerce backend"))
        .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
        .components(
            new Components()
                .addSecuritySchemes(
                    BEARER_AUTH,
                    new SecurityScheme()
                        .name(BEARER_AUTH)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
  }

  @Bean
  public OperationCustomizer acceptLanguageHeaderCustomizer() {
    return (operation, handlerMethod) -> {
      boolean hasHeader =
          operation.getParameters() != null
              && operation.getParameters().stream()
                  .anyMatch(
                      param ->
                          ParameterIn.HEADER.toString().equals(param.getIn())
                              && "Accept-Language".equalsIgnoreCase(param.getName()));

      if (!hasHeader) {
        StringSchema schema = new StringSchema();
        schema.setEnum(List.of("en", "km"));
        schema.setDefault("en");

        operation.addParametersItem(
            new Parameter()
                .in(ParameterIn.HEADER.toString())
                .name("Accept-Language")
                .description("Preferred response language")
                .required(false)
                .schema(schema));
      }
      return operation;
    };
  }
}

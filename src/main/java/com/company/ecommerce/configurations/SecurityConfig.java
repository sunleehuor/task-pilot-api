package com.company.ecommerce.configurations;

import com.company.ecommerce.security.filters.JwtAuthenticationFilter;
import com.company.ecommerce.security.handlers.ApiAccessDeniedHandler;
import com.company.ecommerce.security.handlers.ApiAuthenticationEntryPoint;
import com.company.ecommerce.security.matchers.PublicEndpointRequestMatcher;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties({JwtProperties.class, AuditMaskingProperties.class})
@RequiredArgsConstructor
public class SecurityConfig {
  private final ApiAuthenticationEntryPoint authenticationEntryPoint;
  private final ApiAccessDeniedHandler accessDeniedHandler;
  private final JwtAuthenticationFilter jwtAuthenticationFilter;
  private final PublicEndpointRequestMatcher publicEndpointRequestMatcher;

  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http, @Value("${springdoc.swagger-ui.enabled:true}") boolean swaggerEnabled)
      throws Exception {

    return http.cors(Customizer.withDefaults())
        // REST API does not need CSRF for stateless bearer-token auth
        .csrf(AbstractHttpConfigurer::disable)

        // No server-side session
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

        // REST API authorization
        .authorizeHttpRequests(
            auth -> {
              auth.requestMatchers(publicEndpointRequestMatcher)
                  .permitAll()
                  .requestMatchers("/actuator/health")
                  .permitAll();
              if (swaggerEnabled) {
                auth.requestMatchers(
                        "/swagger",
                        "/swagger/**",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html")
                    .permitAll();
              }
              auth.requestMatchers(HttpMethod.OPTIONS, "/**")
                  .permitAll()
                  .anyRequest()
                  .authenticated();
            })

        // Disable browser-based authentication
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)

        // Authenticate Bearer JWT before UsernamePasswordAuthenticationFilter
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)

        // Return 401 instead of redirecting to login page
        .exceptionHandling(
            exception ->
                exception
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler))
        .build();
  }

  @Bean
  public static PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }
}

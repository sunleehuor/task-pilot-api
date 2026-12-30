package com.company.taskpilot.configurations;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;

/** Configures Redis template serialization using String keys and JSON values. */
@Slf4j
@Configuration
public class RedisConfig {

  @Bean
  public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
    RedisTemplate<String, Object> template = new RedisTemplate<>();
    template.setConnectionFactory(connectionFactory);

    RedisSerializer<String> keySerializer = RedisSerializer.string();
    RedisSerializer<Object> valueSerializer = RedisSerializer.json();

    template.setKeySerializer(keySerializer);
    template.setHashKeySerializer(keySerializer);
    template.setValueSerializer(valueSerializer);
    template.setHashValueSerializer(valueSerializer);
    template.afterPropertiesSet();

    return template;
  }

  /** Verifies Redis connectivity on application startup so the app fails fast if unreachable. */
  @Bean
  public ApplicationRunner redisConnectionCheck(RedisConnectionFactory connectionFactory) {
    return args -> {
      try (RedisConnection connection = connectionFactory.getConnection()) {
        String pong = connection.ping();
        log.info("Redis connection verified: {}", pong);
      }
    };
  }
}

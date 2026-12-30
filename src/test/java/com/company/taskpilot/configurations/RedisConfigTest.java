package com.company.taskpilot.configurations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JdkSerializationRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.data.redis.serializer.StringRedisSerializer;

class RedisConfigTest {

  private final RedisConfig redisConfig = new RedisConfig();

  @Test
  void redisTemplateConfiguresStringKeysAndJsonValues() {
    RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

    RedisTemplate<String, Object> template = redisConfig.redisTemplate(connectionFactory);

    assertThat(template.getConnectionFactory()).isSameAs(connectionFactory);
    assertThat(template.getKeySerializer()).isInstanceOf(StringRedisSerializer.class);
    assertThat(template.getHashKeySerializer()).isInstanceOf(StringRedisSerializer.class);
    assertThat(template.getValueSerializer())
        .isNotNull()
        .isNotInstanceOf(JdkSerializationRedisSerializer.class);
    assertThat(template.getHashValueSerializer())
        .isNotNull()
        .isNotInstanceOf(JdkSerializationRedisSerializer.class);
  }

  @Test
  void redisConnectionCheckPingsAndClosesConnection() throws Exception {
    RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);
    RedisConnection connection = mock(RedisConnection.class);
    when(connectionFactory.getConnection()).thenReturn(connection);
    when(connection.ping()).thenReturn("PONG");

    ApplicationRunner runner = redisConfig.redisConnectionCheck(connectionFactory);
    runner.run(null);

    verify(connection).ping();
    verify(connection).close();
  }

  @Test
  void redisConnectionCheckFailsFastWhenRedisIsUnreachable() {
    RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);
    when(connectionFactory.getConnection())
        .thenThrow(new RedisConnectionFailureException("Connection refused"));

    ApplicationRunner runner = redisConfig.redisConnectionCheck(connectionFactory);

    assertThatThrownBy(() -> runner.run(null)).isInstanceOf(RedisConnectionFailureException.class);
  }

  @Test
  void jsonValueSerializer_roundTripsHashMapButRejectsImmutableMap() {
    RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);
    RedisTemplate<String, Object> template = redisConfig.redisTemplate(connectionFactory);
    @SuppressWarnings("unchecked")
    RedisSerializer<Object> serializer = (RedisSerializer<Object>) template.getValueSerializer();

    Map<String, String> hashMap = new HashMap<>();
    hashMap.put("otp", "654321");
    byte[] serializedHashMap = serializer.serialize(hashMap);
    assertThat(serializer.deserialize(serializedHashMap)).isEqualTo(hashMap);

    byte[] serializedImmutableMap = serializer.serialize(Map.of("otp", "654321"));
    assertThatThrownBy(() -> serializer.deserialize(serializedImmutableMap))
        .isInstanceOf(SerializationException.class);
  }
}

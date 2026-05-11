package com.ssafy.anvi.app.global.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Slf4j
@Configuration
public class RedisConfig {
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        StringRedisSerializer keySerializer = new StringRedisSerializer();
        GenericJackson2JsonRedisSerializer valueSerializer = new GenericJackson2JsonRedisSerializer();
        template.setKeySerializer(keySerializer);
        template.setValueSerializer(valueSerializer);
        template.setHashKeySerializer(keySerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }

    @Bean
    public ApplicationRunner redisFailFastRunner(RedisConnectionFactory connectionFactory) {
        return args -> {
            RedisConnection connection = connectionFactory.getConnection();
            try {
                String pong = connection.ping();
                if (!"PONG".equalsIgnoreCase(pong)) {
                    throw new IllegalStateException("Redis ping failed: " + pong);
                }
                log.info("[REDIS] Connected. ping={}", pong);
            } catch (Exception e) {
                throw new IllegalStateException("Redis fail-fast check failed", e);
            } finally {
                connection.close();
            }
        };
    }

    @Bean
    public ApplicationRunner enableKeyspaceNotifications(RedisTemplate<String, Object> redisTemplate) {
        return args -> {
            redisTemplate.execute((RedisCallback<Void>) connection -> {
                // E: Keyevent 이벤트(__keyevent@*__ 채널)
                // x: expired 이벤트만
                connection.serverCommands().setConfig("notify-keyspace-events","Ex");

                return null;
            });
            log.info("[REDIS] Keyspace Notification 활성화(Ex)");
        };
    }
}
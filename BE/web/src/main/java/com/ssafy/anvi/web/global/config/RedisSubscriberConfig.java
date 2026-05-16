package com.ssafy.anvi.web.global.config;

import com.ssafy.anvi.web.global.redis.RedisMessageSubscriber;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.util.List;

@Configuration
@RequiredArgsConstructor
public class RedisSubscriberConfig {
    private final RedisConnectionFactory redisConnectionFactory;
    private final RedisMessageSubscriber subscriber;

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer() {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();

        container.setConnectionFactory(redisConnectionFactory);

        List.of(
                "EXAMINEE_CONNECTED",
                "EXAMINEE_DISCONNECTED",
                "EXAMINEE_PAUSED",
                "DETECTION_ALERT",
                "EXAM_STARTED",
                "EXAM_COMPLETED",
                "EXAM_CANCELLED"
        ).forEach(channel -> container.addMessageListener(subscriber, new ChannelTopic(channel)));

        return container;
    }
}

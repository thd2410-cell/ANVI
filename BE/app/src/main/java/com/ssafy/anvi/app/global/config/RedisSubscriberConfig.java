package com.ssafy.anvi.app.global.config;

import com.ssafy.anvi.app.global.redis.ExamEventSubscriber;
import com.ssafy.anvi.app.global.redis.HeartbeatExpiryListener;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.util.List;

@Configuration
@RequiredArgsConstructor
public class RedisSubscriberConfig {
    private final RedisConnectionFactory connectionFactory;
    private final ExamEventSubscriber examEventSubscriber;
    private final HeartbeatExpiryListener heartbeatExpiryListener;

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer() {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);

        List.of("EXAM_STARTED", "EXAM_COMPLETED", "EXAM_CANCELLED")
                .forEach(channel -> container.addMessageListener(examEventSubscriber, new ChannelTopic(channel)));

        container.addMessageListener(heartbeatExpiryListener, new PatternTopic("__keyevent@*__:expired"));

        return container;
    }
}

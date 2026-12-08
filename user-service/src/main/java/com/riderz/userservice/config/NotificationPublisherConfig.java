package com.riderz.userservice.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationPublisherConfig {

    public static final String NOTIFICATION_EXCHANGE =
            "riderz.notification.exchange";

    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(
                NOTIFICATION_EXCHANGE,
                true,
                false
        );
    }

    @Bean
    public JacksonJsonMessageConverter jacksonJsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
package com.riderz.paymentservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentRabbitMQConfig {

    public static final String BOOKING_EXCHANGE =
            "riderz.booking.exchange";

    public static final String PAYMENT_CANCELLATION_QUEUE =
            "riderz.payment.cancellation.queue";

    public static final String BOOKING_CANCELLED_ROUTING_KEY =
            "booking.cancelled";
    
    public static final String NOTIFICATION_EXCHANGE =
            "riderz.notification.exchange";

    @Bean
    public TopicExchange bookingExchange() {
        return new TopicExchange(
                BOOKING_EXCHANGE,
                true,
                false);
    }

    @Bean
    public Queue paymentCancellationQueue() {
        return QueueBuilder
                .durable(PAYMENT_CANCELLATION_QUEUE)
                .build();
    }

    @Bean
    public Binding paymentCancellationBinding(
            Queue paymentCancellationQueue,
            TopicExchange bookingExchange) {

        return BindingBuilder
                .bind(paymentCancellationQueue)
                .to(bookingExchange)
                .with(BOOKING_CANCELLED_ROUTING_KEY);
    }

    @Bean
    public JacksonJsonMessageConverter jacksonJsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public TopicExchange notificationExchange() {
            return new TopicExchange(
                            NOTIFICATION_EXCHANGE,
                            true,
                            false);
    }
}

package com.riderz.notificationservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;

@Configuration
public class NotificationRabbitMQConfig {

    public static final String NOTIFICATION_EXCHANGE =
            "riderz.notification.exchange";

    public static final String NOTIFICATION_QUEUE =
            "riderz.notification.queue";

    public static final String NOTIFICATION_DLX =
            "riderz.notification.dlx";

    public static final String NOTIFICATION_DLQ =
            "riderz.notification.dlq";

    public static final String NOTIFICATION_DEAD_ROUTING_KEY =
            "notification.dead";

    public static final String USER_REGISTERED_ROUTING_KEY =
            "user.registered";

    public static final String BOOKING_CONFIRMED_ROUTING_KEY =
            "booking.confirmed";

    public static final String BOOKING_CANCELLED_ROUTING_KEY =
            "booking.cancelled";

    public static final String RIDE_CANCELLED_ROUTING_KEY =
            "ride.cancelled";

    public static final String RIDE_STARTED_ROUTING_KEY =
            "ride.started";

    public static final String RIDE_COMPLETED_ROUTING_KEY =
            "ride.completed";

    public static final String PAYMENT_UPDATED_ROUTING_KEY =
            "payment.updated";

    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(
                NOTIFICATION_EXCHANGE,
                true,
                false
        );
    }

    @Bean
    public TopicExchange notificationDeadLetterExchange() {
        return new TopicExchange(
                NOTIFICATION_DLX,
                true,
                false
        );
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder
                .durable(NOTIFICATION_QUEUE)
                .deadLetterExchange(NOTIFICATION_DLX)
                .deadLetterRoutingKey(NOTIFICATION_DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue notificationDeadLetterQueue() {
        return QueueBuilder
                .durable(NOTIFICATION_DLQ)
                .build();
    }

    @Bean
    public Binding notificationDeadLetterBinding(
            @Qualifier("notificationDeadLetterQueue") Queue notificationDeadLetterQueue,
            @Qualifier("notificationDeadLetterExchange") TopicExchange notificationDeadLetterExchange) {

        return BindingBuilder
                .bind(notificationDeadLetterQueue)
                .to(notificationDeadLetterExchange)
                .with(NOTIFICATION_DEAD_ROUTING_KEY);
    }

    @Bean
    public Binding userRegisteredBinding(
            @Qualifier("notificationQueue") Queue notificationQueue,
            @Qualifier("notificationExchange") TopicExchange notificationExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(notificationExchange)
                .with(USER_REGISTERED_ROUTING_KEY);
    }

    @Bean
    public Binding bookingConfirmedBinding(
            @Qualifier("notificationQueue") Queue notificationQueue,
            @Qualifier("notificationExchange") TopicExchange notificationExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(notificationExchange)
                .with(BOOKING_CONFIRMED_ROUTING_KEY);
    }

    @Bean
    public Binding bookingCancelledBinding(
            @Qualifier("notificationQueue") Queue notificationQueue,
            @Qualifier("notificationExchange") TopicExchange notificationExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(notificationExchange)
                .with(BOOKING_CANCELLED_ROUTING_KEY);
    }

    @Bean
    public Binding rideCancelledBinding(
            @Qualifier("notificationQueue") Queue notificationQueue,
            @Qualifier("notificationExchange") TopicExchange notificationExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(notificationExchange)
                .with(RIDE_CANCELLED_ROUTING_KEY);
    }

    @Bean
    public Binding rideStartedBinding(
            @Qualifier("notificationQueue") Queue notificationQueue,
            @Qualifier("notificationExchange") TopicExchange notificationExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(notificationExchange)
                .with(RIDE_STARTED_ROUTING_KEY);
    }

    @Bean
    public Binding rideCompletedBinding(
            @Qualifier("notificationQueue") Queue notificationQueue,
            @Qualifier("notificationExchange") TopicExchange notificationExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(notificationExchange)
                .with(RIDE_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public Binding paymentUpdatedBinding(
            @Qualifier("notificationQueue") Queue notificationQueue,
            @Qualifier("notificationExchange") TopicExchange notificationExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(notificationExchange)
                .with(PAYMENT_UPDATED_ROUTING_KEY);
    }

    @Bean
    public JacksonJsonMessageConverter jacksonJsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}

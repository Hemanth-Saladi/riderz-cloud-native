package com.riderz.bookingservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String RIDE_EXCHANGE =
            "riderz.ride.exchange";

    public static final String BOOKING_EXCHANGE =
            "riderz.booking.exchange";

    public static final String BOOKING_QUEUE =
            "riderz.booking.queue";

    public static final String RIDE_CANCELLED_ROUTING_KEY =
            "ride.cancelled";

    public static final String RIDE_COMPLETED_ROUTING_KEY =
            "ride.completed";

    public static final String RIDE_STARTED_ROUTING_KEY =
            "ride.started";

    public static final String NOTIFICATION_EXCHANGE =
            "riderz.notification.exchange";

    @Bean
    public TopicExchange rideExchange() {
        return new TopicExchange(
                RIDE_EXCHANGE,
                true,
                false);
    }

    @Bean
    public TopicExchange bookingExchange() {
        return new TopicExchange(
                BOOKING_EXCHANGE,
                true,
                false);
    }

    @Bean
    public Queue bookingQueue() {
        return QueueBuilder
                .durable(BOOKING_QUEUE)
                .build();
    }

    @Bean
    public Binding bookingCancellationBinding(
            Queue bookingQueue,
            @Qualifier("rideExchange") TopicExchange rideExchange) {

        return BindingBuilder
                .bind(bookingQueue)
                .to(rideExchange)
                .with(RIDE_CANCELLED_ROUTING_KEY);
    }

    @Bean
    public Binding bookingCompletionBinding(
            Queue bookingQueue,
            @Qualifier("rideExchange") TopicExchange rideExchange) {

        return BindingBuilder
                .bind(bookingQueue)
                .to(rideExchange)
                .with(RIDE_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public Binding bookingStartedBinding(
            Queue bookingQueue,
            @Qualifier("rideExchange") TopicExchange rideExchange) {

        return BindingBuilder
                .bind(bookingQueue)
                .to(rideExchange)
                .with(RIDE_STARTED_ROUTING_KEY);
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
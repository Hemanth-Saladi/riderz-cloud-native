package com.riderz.ridesearchservice.config;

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

    public static final String RIDE_SEARCH_QUEUE =
            "riderz.ride.search.queue";

    @Bean
    public TopicExchange rideExchange() {
        return new TopicExchange(RIDE_EXCHANGE, true, false);
    }

    @Bean
    public Queue rideSearchQueue() {
        return QueueBuilder.durable(RIDE_SEARCH_QUEUE).build();
    }

    @Bean
    public Binding rideSearchBinding(
            @Qualifier("rideSearchQueue") Queue queue,
            @Qualifier("rideExchange") TopicExchange exchange) {

        return BindingBuilder
                .bind(queue)
                .to(exchange)
                .with("ride.*");
    }

    @Bean
    public JacksonJsonMessageConverter jacksonJsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}

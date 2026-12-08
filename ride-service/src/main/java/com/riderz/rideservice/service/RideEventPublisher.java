package com.riderz.rideservice.service;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.riderz.rideservice.config.RabbitMQConfig;
import com.riderz.rideservice.event.RideEvent;
import com.riderz.rideservice.model.Ride;

@Service
public class RideEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RideEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishRideEvent(String eventType, Ride ride) {

        RideEvent event = new RideEvent(eventType, ride);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.RIDE_EXCHANGE,
                eventType,
                event);
    }
}
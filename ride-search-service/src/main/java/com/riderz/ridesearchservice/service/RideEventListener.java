package com.riderz.ridesearchservice.service;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.riderz.ridesearchservice.config.RabbitMQConfig;
import com.riderz.ridesearchservice.dto.RideEvent;

@Component
public class RideEventListener {

    private final RideEventConsumer rideEventConsumer;

    public RideEventListener(
            RideEventConsumer rideEventConsumer) {

        this.rideEventConsumer = rideEventConsumer;
    }

    @RabbitListener(
            queues = RabbitMQConfig.RIDE_SEARCH_QUEUE)
    public void receiveRideEvent(RideEvent event) {

        rideEventConsumer.processRideEvent(event);
    }
}

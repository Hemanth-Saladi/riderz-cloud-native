package com.riderz.bookingservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.riderz.bookingservice.model.CancelledRide;

public interface CancelledRideRepository
        extends MongoRepository<CancelledRide, String> {
}

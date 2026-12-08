package com.riderz.rideservice.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.riderz.rideservice.model.Ride;
import com.riderz.rideservice.model.RideStatus;

public interface RideRepository extends MongoRepository<Ride, String> {

    List<Ride> findByRiderId(String riderId);

    List<Ride> findByStatus(RideStatus status);

}
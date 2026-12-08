package com.riderz.userservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.riderz.userservice.model.Amenity;

public interface AmenityRepository
        extends MongoRepository<Amenity, String> {

    Optional<Amenity> findByNormalizedName(String normalizedName);

    List<Amenity> findAllByOrderByNameAsc();

    boolean existsByNormalizedName(String normalizedName);
}
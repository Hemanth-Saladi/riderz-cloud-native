package com.riderz.ridesearchservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.riderz.ridesearchservice.model.RideSearchDocument;

public interface RideSearchRepository
        extends MongoRepository<RideSearchDocument, String> {
}

package com.riderz.userservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.userservice.dto.AmenityRequest;
import com.riderz.userservice.dto.AmenityResponse;
import com.riderz.userservice.model.Amenity;
import com.riderz.userservice.repository.AmenityRepository;

@Service
public class AmenityService {

    private final AmenityRepository amenityRepository;

    public AmenityService(AmenityRepository amenityRepository) {
        this.amenityRepository = amenityRepository;
    }

    public List<AmenityResponse> getAllAmenities() {

        return amenityRepository.findAllByOrderByNameAsc()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    public AmenityResponse addAmenity(AmenityRequest request) {

        String name = request.getName().trim();

        String normalizedName = name.toLowerCase(Locale.ROOT);

        if (amenityRepository.existsByNormalizedName(normalizedName)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Amenity already exists");
        }

        Amenity amenity = new Amenity();

        amenity.setName(name);
        amenity.setNormalizedName(normalizedName);
        amenity.setCreatedAt(LocalDateTime.now());

        try {
            Amenity savedAmenity = amenityRepository.save(amenity);
            return convertToResponse(savedAmenity);

        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Amenity already exists");
        }
    }

    private AmenityResponse convertToResponse(Amenity amenity) {

        return new AmenityResponse(
                amenity.getId(),
                amenity.getName());
    }
}
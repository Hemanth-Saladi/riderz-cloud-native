package com.riderz.userservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.riderz.userservice.model.Amenity;
import com.riderz.userservice.repository.AmenityRepository;

@Component
public class AmenityDataInitializer implements CommandLineRunner {

    private final AmenityRepository amenityRepository;

    public AmenityDataInitializer(AmenityRepository amenityRepository) {
        this.amenityRepository = amenityRepository;
    }

    @Override
    public void run(String... args) {

        List<String> defaults = List.of(
                "Air Conditioning",
                "Music System",
                "Charging Port",
                "Wi-Fi",
                "USB Charging"
        );

        for (String name : defaults) {

            String normalizedName = name.toLowerCase(Locale.ROOT);

            if (!amenityRepository.existsByNormalizedName(normalizedName)) {

                Amenity amenity = new Amenity();

                amenity.setName(name);
                amenity.setNormalizedName(normalizedName);
                amenity.setCreatedAt(LocalDateTime.now());

                amenityRepository.save(amenity);
            }
        }
    }
}
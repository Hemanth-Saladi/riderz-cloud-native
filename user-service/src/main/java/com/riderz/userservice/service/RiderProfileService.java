package com.riderz.userservice.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.riderz.userservice.dto.RiderProfileRequest;
import com.riderz.userservice.dto.RiderProfileResponse;
import com.riderz.userservice.model.RiderProfile;
import com.riderz.userservice.model.User;
import com.riderz.userservice.repository.UserRepository;
import com.riderz.userservice.repository.AmenityRepository;


@Service
public class RiderProfileService {

    private final UserRepository userRepository;
    private final AmenityRepository amenityRepository;

    public RiderProfileService(
            UserRepository userRepository,
            AmenityRepository amenityRepository) {

        this.userRepository = userRepository;
        this.amenityRepository = amenityRepository;
    }

    public RiderProfileResponse updateRiderProfile(
            String email, RiderProfileRequest request) {

        if (request.getSeatingCapacity() != 5 &&
            request.getSeatingCapacity() != 7) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Seating capacity must be either 5 or 7"
            );
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found"
                ));

        RiderProfile profile = new RiderProfile();

        String identityNumber = request.getDemoIdentityNumber();

        if (identityNumber != null) {
            identityNumber = identityNumber.trim();
        }

        if (identityNumber != null && identityNumber.isEmpty()) {
            identityNumber = null;
        }

        profile.setDemoIdentityNumber(identityNumber);
        profile.setVehicleName(request.getVehicleName().trim());
        profile.setSeatingCapacity(request.getSeatingCapacity());

        List<String> amenities = new ArrayList<>();

        if (request.getAmenities() != null) {

            for (String amenityName : request.getAmenities()) {

                String normalizedName = amenityName.trim().toLowerCase(Locale.ROOT);

                String savedName = amenityRepository
                        .findByNormalizedName(normalizedName)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Invalid amenity: " + amenityName))
                        .getName();

                if (!amenities.contains(savedName)) {
                    amenities.add(savedName);
                }
            }
        }

        profile.setAmenities(amenities);
        profile.setFixedPickupLocation(
            request.getFixedPickupLocation()
        );

        profile.setProfileCompleted(true);

        user.setRiderProfile(profile);

        userRepository.save(user);

        return convertToResponse(profile);
    }

    public RiderProfileResponse getRiderProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found"
                ));

        if (user.getRiderProfile() == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Rider profile not found"
            );
        }

        return convertToResponse(user.getRiderProfile());
    }

    private RiderProfileResponse convertToResponse(
            RiderProfile profile) {

        return new RiderProfileResponse(
            profile.getVehicleName(),
            profile.getSeatingCapacity(),
            profile.getAmenities(),
            profile.getFixedPickupLocation(),
            profile.getDemoIdentityNumber() != null,
            profile.isProfileCompleted()
        );
    }
}

package com.solvio.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.entity.ServiceProvider;
import com.solvio.entity.User;
import com.solvio.repository.ServiceProviderRepository;
import com.solvio.repository.UserRepository;

@Service
public class ServiceProviderService {

    private final ServiceProviderRepository serviceProviderRepository;
    private final UserRepository userRepository;

    public ServiceProviderService(
            ServiceProviderRepository serviceProviderRepository,
            UserRepository userRepository) {

        this.serviceProviderRepository = serviceProviderRepository;
        this.userRepository = userRepository;
    }

    public ServiceProvider createProvider(
            ServiceProvider provider,
            String authenticatedEmail) {

        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                    )
                );

        if (!"SERVICE_PROVIDER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can create provider profiles"
            );
        }

        if (serviceProviderRepository
                .existsByUserUserId(user.getUserId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Service provider profile already exists"
            );
        }

        provider.setUser(user);
        provider.setVerificationStatus("PENDING");
        provider.setAvailabilityStatus("AVAILABLE");

        return serviceProviderRepository.save(provider);
    }

    public ServiceProvider getOwnProfile(String authenticatedEmail) {
        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                    )
                );

        if (!"SERVICE_PROVIDER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can access provider profile"
            );
        }

        ServiceProvider provider =
                serviceProviderRepository.findByUserUserId(user.getUserId());

        if (provider == null) {
            provider = new ServiceProvider();
            provider.setUser(user);
            provider.setBusinessName(user.getFullName());
            provider.setServiceLocation(user.getCity());
            provider.setExperienceYears(0);
            provider.setAvailabilityStatus("AVAILABLE");
            provider.setVerificationStatus("PENDING");
            provider = serviceProviderRepository.save(provider);
        }

        return provider;
    }

    public List<ServiceProvider> getAllProviders() {
        return serviceProviderRepository.findAll();
    }

    public ServiceProvider getProviderById(Long providerId) {

        return serviceProviderRepository.findById(providerId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service provider not found"
                    )
                );
    }

    public ServiceProvider getProviderByUserId(Long userId) {

        ServiceProvider provider =
                serviceProviderRepository.findByUserUserId(userId);

        if (provider == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Service provider not found"
            );
        }

        return provider;
    }

    // Update own provider profile
    public ServiceProvider updateOwnProfile(
            ServiceProvider updatedProvider,
            String authenticatedEmail) {

        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                    )
                );

        if (!"SERVICE_PROVIDER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can update their profiles"
            );
        }

        ServiceProvider existingProvider =
                serviceProviderRepository.findByUserUserId(
                        user.getUserId()
                );

        if (existingProvider == null) {
            existingProvider = new ServiceProvider();
            existingProvider.setUser(user);
            existingProvider.setVerificationStatus("PENDING");
            existingProvider.setAvailabilityStatus("AVAILABLE");
        }

        if (updatedProvider.getBusinessName() != null) {
            existingProvider.setBusinessName(
                    updatedProvider.getBusinessName()
            );
        }

        if (updatedProvider.getServiceDescription() != null) {
            existingProvider.setServiceDescription(
                    updatedProvider.getServiceDescription()
            );
        }

        if (updatedProvider.getExperienceYears() != null) {
            existingProvider.setExperienceYears(
                    updatedProvider.getExperienceYears()
            );
        }

        if (updatedProvider.getServiceLocation() != null) {
            existingProvider.setServiceLocation(
                    updatedProvider.getServiceLocation()
            );
        }

        if (updatedProvider.getAvailabilityStatus() != null) {
            existingProvider.setAvailabilityStatus(
                    updatedProvider.getAvailabilityStatus()
            );
        }

        return serviceProviderRepository.save(existingProvider);
    }

    // Deactivate own provider profile
    public void deactivateOwnProfile(String authenticatedEmail) {

        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                    )
                );

        if (!"SERVICE_PROVIDER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can deactivate their profiles"
            );
        }

        ServiceProvider provider =
                serviceProviderRepository.findByUserUserId(
                        user.getUserId()
                );

        if (provider == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Provider profile not found"
            );
        }

        provider.setAvailabilityStatus("INACTIVE");

        serviceProviderRepository.save(provider);
    }
}

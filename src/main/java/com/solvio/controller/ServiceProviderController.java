package com.solvio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.solvio.entity.ServiceProvider;
import com.solvio.service.ServiceProviderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/providers")
public class ServiceProviderController {

    private final ServiceProviderService serviceProviderService;

    public ServiceProviderController(
            ServiceProviderService serviceProviderService) {

        this.serviceProviderService = serviceProviderService;
    }

    @PostMapping
    public ResponseEntity<ServiceProvider> createProvider(
            @Valid @RequestBody ServiceProvider provider,
            Authentication authentication) {

        ServiceProvider savedProvider =
                serviceProviderService.createProvider(
                        provider,
                        authentication.getName()
                );

        return new ResponseEntity<>(
                savedProvider,
                HttpStatus.CREATED
        );
    }

    @GetMapping("/me")
    public ResponseEntity<ServiceProvider> getOwnProfile(
            Authentication authentication) {

        return ResponseEntity.ok(
                serviceProviderService.getOwnProfile(authentication.getName())
        );
    }

    @GetMapping
    public ResponseEntity<List<ServiceProvider>> getAllProviders() {

        return ResponseEntity.ok(
                serviceProviderService.getAllProviders()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServiceProvider> getProviderById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                serviceProviderService.getProviderById(id)
        );
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ServiceProvider> getProviderByUserId(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                serviceProviderService.getProviderByUserId(userId)
        );
    }

    // Update own provider profile
    @PutMapping("/me")
    public ResponseEntity<ServiceProvider> updateOwnProfile(
            @Valid @RequestBody ServiceProvider updatedProvider,
            Authentication authentication) {

        ServiceProvider updated =
                serviceProviderService.updateOwnProfile(
                        updatedProvider,
                        authentication.getName()
                );

        return ResponseEntity.ok(updated);
    }

    // Deactivate own provider profile
    @DeleteMapping("/me")
    public ResponseEntity<String> deactivateOwnProfile(
            Authentication authentication) {

        serviceProviderService.deactivateOwnProfile(
                authentication.getName()
        );

        return ResponseEntity.ok(
                "Service provider profile deactivated successfully"
        );
    }
}

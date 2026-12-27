package com.solvio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.solvio.dto.ServiceRequestDTO;
import com.solvio.dto.ServiceRequestResponse;
import com.solvio.service.ServiceRequestService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/service-requests")
@Validated
public class ServiceRequestController {

    private final ServiceRequestService serviceRequestService;

    public ServiceRequestController(
            ServiceRequestService serviceRequestService) {
        this.serviceRequestService = serviceRequestService;
    }

    // Create a new service request
    @PostMapping
    public ResponseEntity<ServiceRequestResponse> createRequest(
            @Valid @RequestBody ServiceRequestDTO dto,
            Authentication authentication) {

        ServiceRequestResponse request = serviceRequestService.createRequest(
                dto,
                authentication.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(request);
    }

    // Get logged-in customer's requests
    @GetMapping("/my-requests")
    public ResponseEntity<List<ServiceRequestResponse>> getMyRequests(
            Authentication authentication) {

        List<ServiceRequestResponse> requests =
                serviceRequestService.getCustomerRequests(
                        authentication.getName()
                );

        return ResponseEntity.ok(requests);
    }

    // Provider views available OPEN requests
    @GetMapping("/available")
    public ResponseEntity<List<ServiceRequestResponse>> getAvailableRequests(
            Authentication authentication) {

        return ResponseEntity.ok(
                serviceRequestService.getAvailableRequestsForProvider(
                        authentication.getName()
                )
        );
    }

    // Authorized view of a single service request's full details
    @GetMapping("/{requestId}")
    public ResponseEntity<ServiceRequestResponse> getRequestDetails(
            @PathVariable Long requestId,
            Authentication authentication) {

        return ResponseEntity.ok(
                serviceRequestService.getRequestDetails(
                        requestId,
                        authentication.getName()
                )
        );
    }

    // Get all service requests (ADMIN)
    @GetMapping
    public ResponseEntity<List<ServiceRequestResponse>> getAllRequests() {

        return ResponseEntity.ok(
                serviceRequestService.getAllRequests()
        );
    }
}

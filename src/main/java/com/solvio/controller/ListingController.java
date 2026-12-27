
package com.solvio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.solvio.dto.ListingRequest;
import com.solvio.dto.ListingResponse;
import com.solvio.dto.SearchListingsRequest;
import com.solvio.service.ListingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/listings")
public class ListingController {

    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    // Create Listing
    @PostMapping
    public ResponseEntity<ListingResponse> createListing(
            @Valid @RequestBody ListingRequest request,
            Authentication authentication) {

        ListingResponse response =
                listingService.createListing(
                        request,
                        authentication.getName()
                );

        return new ResponseEntity<>(
                response,
                HttpStatus.CREATED
        );
    }

    // Get All Listings
    @GetMapping
    public ResponseEntity<List<ListingResponse>> getAllListings() {

        return ResponseEntity.ok(
                listingService.getAllListings()
        );
    }

    // Search and Filter Listings
    @PostMapping("/search")
    public ResponseEntity<List<ListingResponse>> searchListings(
            @RequestBody SearchListingsRequest request) {

        return ResponseEntity.ok(
                listingService.searchListings(request)
        );
    }

    // Get Listing By ID
    @GetMapping("/{id}")
    public ResponseEntity<ListingResponse> getListingById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                listingService.getListingById(id)
        );
    }

    // Get Own Listings
    @GetMapping("/my")
    public ResponseEntity<List<ListingResponse>> getMyListings(
            Authentication authentication) {

        return ResponseEntity.ok(
                listingService.getListingsByUser(
                        authentication.getName()
                )
        );
    }

    // Update Own Listing
    @PutMapping("/{id}")
    public ResponseEntity<ListingResponse> updateListing(
            @PathVariable Long id,
            @Valid @RequestBody ListingRequest request,
            Authentication authentication) {

        ListingResponse response =
                listingService.updateListing(
                        id,
                        request,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    // Delete Own Listing
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteListing(
            @PathVariable Long id,
            Authentication authentication) {

        listingService.deleteListing(
                id,
                authentication.getName()
        );

        return ResponseEntity.ok(
                "Listing deleted successfully"
        );
    }
}

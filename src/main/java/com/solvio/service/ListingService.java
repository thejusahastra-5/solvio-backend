
package com.solvio.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solvio.dto.ListingRequest;
import com.solvio.dto.ListingResponse;
import com.solvio.dto.SearchListingsRequest;
import com.solvio.entity.Category;
import com.solvio.entity.Listing;
import com.solvio.entity.User;
import com.solvio.repository.CategoryRepository;
import com.solvio.repository.ListingRepository;
import com.solvio.repository.UserRepository;

@Service
@Transactional
public class ListingService {

    private final ListingRepository listingRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public ListingService(
            ListingRepository listingRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository) {

        this.listingRepository = listingRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    // Create Listing
    public ListingResponse createListing(
            ListingRequest request, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        validateListingRole(user, request.getListingType());

        Category category = categoryRepository
                .findById(request.getCategoryId())
                .orElseThrow(() ->
                        new RuntimeException("Category not found"));

        Listing listing = new Listing();

        listing.setUser(user);
        listing.setCategory(category);
        listing.setTitle(request.getTitle());
        listing.setDescription(request.getDescription());
        listing.setListingType(
                request.getListingType().trim().toUpperCase(Locale.ROOT));
        listing.setPrice(request.getPrice());
        listing.setLocation(request.getLocation());

        Listing savedListing = listingRepository.save(listing);

        return convertToResponse(savedListing);
    }

    // Get All Active Listings
    @Transactional(readOnly = true)
    public List<ListingResponse> getAllListings() {

        return listingRepository.findByIsActiveTrue()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Search and Filter Listings
    @Transactional(readOnly = true)
    public List<ListingResponse> searchListings(
            SearchListingsRequest request) {

        if (request.getMinPrice() != null
                && request.getMaxPrice() != null
                && request.getMinPrice().compareTo(
                        request.getMaxPrice()) > 0) {

            throw new IllegalArgumentException(
                    "Minimum price cannot be greater than maximum price");
        }

        List<Listing> listings = listingRepository.findByIsActiveTrue();

        return listings.stream()

                .filter(listing ->
                        request.getKeyword() == null
                        || request.getKeyword().isBlank()
                        || containsIgnoreCase(listing.getTitle(),
                                request.getKeyword())
                        || containsIgnoreCase(listing.getDescription(),
                                request.getKeyword()))

                .filter(listing ->
                        request.getCategoryId() == null
                        || listing.getCategory().getCategoryId()
                                .equals(request.getCategoryId()))

                .filter(listing ->
                        request.getLocation() == null
                        || request.getLocation().isBlank()
                        || containsIgnoreCase(listing.getLocation(),
                                request.getLocation()))

                .filter(listing ->
                        request.getMinPrice() == null
                        || (listing.getPrice() != null
                        && listing.getPrice().compareTo(
                                request.getMinPrice()) >= 0))

                .filter(listing ->
                        request.getMaxPrice() == null
                        || (listing.getPrice() != null
                        && listing.getPrice().compareTo(
                                request.getMaxPrice()) <= 0))

                .filter(listing ->
                        request.getListingType() == null
                        || request.getListingType().isBlank()
                        || listing.getListingType().equalsIgnoreCase(
                                request.getListingType().trim()))

                .filter(listing ->
                        request.getAvailabilityStatus() == null
                        || request.getAvailabilityStatus().isBlank()
                        || listing.getAvailabilityStatus().equalsIgnoreCase(
                                request.getAvailabilityStatus().trim()))

                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Case-insensitive text matching
    private boolean containsIgnoreCase(
            String value, String search) {

        return value != null
                && value.toLowerCase(Locale.ROOT)
                        .contains(search.trim().toLowerCase(Locale.ROOT));
    }

    // Get Listing By ID
    @Transactional(readOnly = true)
    public ListingResponse getListingById(Long id) {

        Listing listing = listingRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Listing not found"));

        if (!Boolean.TRUE.equals(listing.getIsActive())) {
            throw new RuntimeException("Listing is not active");
        }

        return convertToResponse(listing);
    }

    // Get Listings By Logged-in User
    @Transactional(readOnly = true)
    public List<ListingResponse> getListingsByUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        return listingRepository.findAll()
                .stream()
                .filter(listing ->
                        listing.getUser().getUserId()
                                .equals(user.getUserId()))
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Update Own Listing
    public ListingResponse updateListing(
            Long id, ListingRequest request, String email) {

        Listing listing = listingRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Listing not found"));

        if (!listing.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new RuntimeException(
                    "You are not authorized to update this listing");
        }

        validateListingRole(
                listing.getUser(), request.getListingType());

        Category category = categoryRepository
                .findById(request.getCategoryId())
                .orElseThrow(() ->
                        new RuntimeException("Category not found"));

        listing.setCategory(category);
        listing.setTitle(request.getTitle());
        listing.setDescription(request.getDescription());
        listing.setListingType(
                request.getListingType().trim().toUpperCase(Locale.ROOT));
        listing.setPrice(request.getPrice());
        listing.setLocation(request.getLocation());

        return convertToResponse(
                listingRepository.save(listing));
    }

    // Delete Own Listing
    public void deleteListing(Long id, String email) {

        Listing listing = listingRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Listing not found"));

        if (!listing.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new RuntimeException(
                    "You are not authorized to delete this listing");
        }

        listingRepository.delete(listing);
    }

    // Validate Role and Listing Type
    private void validateListingRole(
            User user, String listingType) {

        if (listingType == null || listingType.isBlank()) {
            throw new RuntimeException("Listing type is required");
        }

        String role = user.getRole()
                .trim().toUpperCase(Locale.ROOT);

        String type = listingType
                .trim().toUpperCase(Locale.ROOT);

        boolean valid = switch (role) {
            case "SERVICE_PROVIDER" -> type.equals("SERVICE");
            case "SELLER" -> type.equals("PRODUCT");
            case "OWNER" -> type.equals("RENTAL");
            default -> false;
        };

        if (!valid) {
            throw new RuntimeException(
                    "Your account role is not allowed to create this listing type");
        }
    }

    // Convert Entity To Response DTO
    private ListingResponse convertToResponse(Listing listing) {

        ListingResponse response = new ListingResponse();

        response.setListingId(listing.getListingId());
        response.setUserId(listing.getUser().getUserId());
        response.setOwnerName(listing.getUser().getFullName());

        response.setCategoryId(
                listing.getCategory().getCategoryId());

        response.setCategoryName(
                listing.getCategory().getCategoryName());

        response.setTitle(listing.getTitle());
        response.setDescription(listing.getDescription());
        response.setListingType(listing.getListingType());
        response.setPrice(listing.getPrice());
        response.setLocation(listing.getLocation());

        response.setAvailabilityStatus(
                listing.getAvailabilityStatus());

        response.setIsActive(listing.getIsActive());
        response.setCreatedAt(listing.getCreatedAt());

        return response;
    }
}

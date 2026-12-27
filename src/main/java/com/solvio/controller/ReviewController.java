package com.solvio.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import com.solvio.dto.ReviewRequest;
import com.solvio.dto.ReviewResponse;
import com.solvio.service.ReviewService;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // Customer submits review
    @PostMapping("/booking/{bookingId}")
    public ResponseEntity<ReviewResponse> createReview(
            @PathVariable Long bookingId,
            @Valid @RequestBody ReviewRequest request,
            Authentication authentication) {

        ReviewResponse review = reviewService.createReview(
                bookingId,
                request.getRating(),
                request.getComment(),
                authentication.getName()
        );

        return ResponseEntity.status(201).body(review);
    }

    // Get reviews received by provider
    @GetMapping("/provider/{providerId}")
    public ResponseEntity<List<ReviewResponse>> getProviderReviews(
            @PathVariable Long providerId) {

        List<ReviewResponse> reviews =
                reviewService.getProviderReviews(providerId);

        return ResponseEntity.ok(reviews);
    }

    // Customer views own reviews
    @GetMapping("/my")
    public ResponseEntity<List<ReviewResponse>> getCustomerReviews(
            Authentication authentication) {

        List<ReviewResponse> reviews =
                reviewService.getCustomerReviews(
                        authentication.getName());

        return ResponseEntity.ok(reviews);
    }
}

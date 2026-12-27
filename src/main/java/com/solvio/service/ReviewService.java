package com.solvio.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.dto.ReviewResponse;
import com.solvio.entity.Booking;
import com.solvio.entity.Review;
import com.solvio.entity.User;
import com.solvio.repository.BookingRepository;
import com.solvio.repository.ReviewRepository;
import com.solvio.repository.UserRepository;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ReviewService(
            ReviewRepository reviewRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    private ReviewResponse toResponse(Review r) {
        ReviewResponse dto = new ReviewResponse();
        dto.setReviewId(r.getReviewId());
        dto.setBookingId(r.getBooking() != null ? r.getBooking().getBookingId() : null);
        if (r.getProvider() != null) {
            dto.setProviderId(r.getProvider().getUserId());
            dto.setProviderName(r.getProvider().getFullName());
        }
        if (r.getCustomer() != null) {
            dto.setCustomerId(r.getCustomer().getUserId());
            dto.setCustomerName(r.getCustomer().getFullName());
        }
        dto.setRating(r.getRating());
        dto.setComment(r.getComment());
        dto.setCreatedAt(r.getCreatedAt());
        return dto;
    }

    // Customer submits review for completed booking
    @Transactional
    public ReviewResponse createReview(
            Long bookingId,
            Integer rating,
            String comment,
            String authenticatedEmail) {

        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can submit reviews");
        }

        if (rating == null || rating < 1 || rating > 5) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rating must be between 1 and 5");
        }

        if (comment != null && comment.length() > 1000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Comment must not exceed 1000 characters");
        }

        Booking booking = bookingRepository
                .findByBookingIdAndQuotation_ServiceRequest_Customer_UserId(
                        bookingId,
                        customer.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Booking not found or unauthorized"));

        if (!"COMPLETED".equals(booking.getBookingStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only completed bookings can be reviewed");
        }

        if (reviewRepository.existsByBooking_BookingId(bookingId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Review already submitted for this booking");
        }

        User provider = booking.getQuotation().getProvider();

        Review review = new Review();
        review.setBooking(booking);
        review.setCustomer(customer);
        review.setProvider(provider);
        review.setRating(rating);
        review.setComment(comment == null ? null : comment.trim());

        Review saved = reviewRepository.save(review);

        notificationService.createNotification(
                provider,
                "New Customer Review",
                customer.getFullName() + " rated your service " + rating + "/5 stars.",
                "REVIEW"
        );

        return toResponse(saved);
    }

    // Get reviews received by a provider
    @Transactional(readOnly = true)
    public List<ReviewResponse> getProviderReviews(Long providerId) {

        User provider = userRepository.findById(providerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Provider not found"));

        if (!"SERVICE_PROVIDER".equals(provider.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected user is not a service provider");
        }

        return reviewRepository.findByProvider_UserId(providerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get reviews submitted by logged-in customer
    @Transactional(readOnly = true)
    public List<ReviewResponse> getCustomerReviews(
            String authenticatedEmail) {

        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can view their reviews");
        }

        return reviewRepository.findByCustomer_UserId(customer.getUserId())
                .stream()
                .map(this::toResponse)
                .toList();
    }
}

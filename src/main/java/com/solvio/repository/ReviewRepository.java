
package com.solvio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.solvio.entity.Review;

public interface ReviewRepository
        extends JpaRepository<Review, Long> {

    List<Review> findByProvider_UserId(Long providerId);

    List<Review> findByCustomer_UserId(Long customerId);

    Optional<Review> findByBooking_BookingId(Long bookingId);

    boolean existsByBooking_BookingId(Long bookingId);
}

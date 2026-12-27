package com.solvio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.solvio.entity.Booking;

@Repository
public interface BookingRepository
        extends JpaRepository<Booking, Long> {

    boolean existsByQuotation_QuotationId(Long quotationId);

    List<Booking> findByQuotation_ServiceRequest_Customer_UserId(Long customerId);

    List<Booking> findByQuotation_Provider_UserId(Long providerId);

    Optional<Booking> findByBookingIdAndQuotation_ServiceRequest_Customer_UserId(
            Long bookingId, Long customerId);

    Optional<Booking> findByBookingIdAndQuotation_Provider_UserId(
            Long bookingId, Long providerId);

    List<Booking> findAllByOrderByBookingDateDesc();

    long countByBookingStatus(String bookingStatus);
}

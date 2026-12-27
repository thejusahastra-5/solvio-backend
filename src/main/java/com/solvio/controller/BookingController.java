package com.solvio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import com.solvio.dto.BookingCancellationRequest;
import com.solvio.dto.BookingResponse;
import com.solvio.dto.BookingStatusUpdateRequest;
import com.solvio.service.BookingService;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Customer creates booking using selected quotation
    @PostMapping("/quotation/{quotationId}")
    public ResponseEntity<BookingResponse> createBooking(
            @PathVariable Long quotationId,
            Authentication authentication) {

        BookingResponse booking = bookingService.createBooking(
                quotationId,
                authentication.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(booking);
    }

    // Customer views own booking history
    @GetMapping("/my")
    public ResponseEntity<List<BookingResponse>> getCustomerBookings(
            Authentication authentication) {

        List<BookingResponse> bookings =
                bookingService.getCustomerBookings(
                        authentication.getName());

        return ResponseEntity.ok(bookings);
    }

    // Provider views assigned bookings
    @GetMapping("/provider/my")
    public ResponseEntity<List<BookingResponse>> getProviderBookings(
            Authentication authentication) {

        List<BookingResponse> bookings =
                bookingService.getProviderBookings(
                        authentication.getName());

        return ResponseEntity.ok(bookings);
    }

    // Authorized user views single booking details
    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingResponse> getBookingById(
            @PathVariable Long bookingId,
            Authentication authentication) {

        return ResponseEntity.ok(
                bookingService.getBookingById(bookingId, authentication.getName())
        );
    }

    // Role-based booking status transition
    @PatchMapping("/{bookingId}/status")
    public ResponseEntity<BookingResponse> updateBookingStatus(
            @PathVariable Long bookingId,
            @Valid @RequestBody BookingStatusUpdateRequest request,
            Authentication authentication) {

        BookingResponse updated = bookingService.updateBookingStatus(
                bookingId,
                request.getStatus(),
                request.getReason(),
                authentication.getName()
        );

        return ResponseEntity.ok(updated);
    }

    // Customer or provider cancels booking
    @PatchMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long bookingId,
            @Valid @RequestBody BookingCancellationRequest request,
            Authentication authentication) {

        BookingResponse cancelledBooking =
                bookingService.cancelBooking(
                        bookingId,
                        request.getCancellationReason(),
                        authentication.getName()
                );

        return ResponseEntity.ok(cancelledBooking);
    }

    // Provider marks own booking as completed
    @PatchMapping("/{bookingId}/complete")
    public ResponseEntity<BookingResponse> completeBooking(
            @PathVariable Long bookingId,
            Authentication authentication) {

        BookingResponse completedBooking =
                bookingService.completeBooking(
                        bookingId,
                        authentication.getName()
                );

        return ResponseEntity.ok(completedBooking);
    }
}

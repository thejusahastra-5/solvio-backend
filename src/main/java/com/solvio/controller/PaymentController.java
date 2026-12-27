package com.solvio.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.solvio.dto.PaymentResponse;
import com.solvio.service.PaymentService;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getGatewayConfig() {
        return ResponseEntity.ok(paymentService.getGatewayConfig());
    }

    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<PaymentResponse> getBookingPayment(
            @PathVariable Long bookingId,
            Authentication authentication) {

        return ResponseEntity.ok(
                paymentService.getPaymentForBooking(bookingId, authentication.getName())
        );
    }

    @PostMapping("/booking/{bookingId}/initiate")
    public ResponseEntity<PaymentResponse> initiateBookingPayment(
            @PathVariable Long bookingId,
            Authentication authentication) {

        return ResponseEntity.ok(
                paymentService.initiatePayment(bookingId, authentication.getName())
        );
    }
}

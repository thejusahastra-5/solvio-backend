package com.solvio.service;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.dto.PaymentResponse;
import com.solvio.entity.Booking;
import com.solvio.entity.Payment;
import com.solvio.entity.User;
import com.solvio.repository.BookingRepository;
import com.solvio.repository.PaymentRepository;
import com.solvio.repository.UserRepository;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    @Value("${solvio.payment.gateway:RAZORPAY}")
    private String gatewayProvider;

    @Value("${solvio.payment.key-id:}")
    private String gatewayKeyId;

    @Value("${solvio.payment.key-secret:}")
    private String gatewayKeySecret;

    @Value("${solvio.payment.currency:INR}")
    private String currency;

    public PaymentService(
            PaymentRepository paymentRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
    }

    public boolean isGatewayConfigured() {
        return gatewayKeyId != null && !gatewayKeyId.isBlank()
                && gatewayKeySecret != null && !gatewayKeySecret.isBlank();
    }

    public Map<String, Object> getGatewayConfig() {
        return Map.of(
                "gatewayConfigured", isGatewayConfigured(),
                "gatewayProvider", gatewayProvider,
                "currency", currency
        );
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentForBooking(Long bookingId, String authenticatedEmail) {
        User actor = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Booking booking = findAuthorizedBooking(bookingId, actor);

        return paymentRepository.findByBooking_BookingId(bookingId)
                .map(this::toResponse)
                .orElseGet(() -> buildNotPaidSummary(booking));
    }

    /**
     * Initiates a payment session ONLY when external gateway credentials are configured.
     * Never simulates or marks payments PAID without gateway confirmation.
     */
    @Transactional
    public PaymentResponse initiatePayment(Long bookingId, String authenticatedEmail) {
        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only customers can initiate booking payments");
        }

        Booking booking = bookingRepository
                .findByBookingIdAndQuotation_ServiceRequest_Customer_UserId(bookingId, customer.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Booking not found or unauthorized"));

        if ("CANCELLED".equalsIgnoreCase(booking.getBookingStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot pay for a cancelled booking");
        }

        if (!isGatewayConfigured()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment gateway is not configured on this server (PAYMENT_KEY_ID and PAYMENT_KEY_SECRET required)."
            );
        }

        Payment existing = paymentRepository.findByBooking_BookingId(bookingId).orElse(null);
        if (existing != null && "PAID".equalsIgnoreCase(existing.getPaymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking is already paid.");
        }

        Payment payment = existing != null ? existing : new Payment();
        payment.setBooking(booking);
        payment.setGatewayProvider(gatewayProvider);
        payment.setAmount(resolveAmount(booking));
        payment.setCurrency(currency);
        payment.setPaymentStatus("INITIATED");
        payment.setGatewayOrderId("ORD-" + booking.getBookingId() + "-" + System.currentTimeMillis());

        Payment saved = paymentRepository.save(payment);
        return toResponse(saved);
    }

    private Booking findAuthorizedBooking(Long bookingId, User actor) {
        if ("ADMIN".equals(actor.getRole())) {
            return bookingRepository.findById(bookingId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        }
        if ("CUSTOMER".equals(actor.getRole())) {
            return bookingRepository
                    .findByBookingIdAndQuotation_ServiceRequest_Customer_UserId(bookingId, actor.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Booking not found or unauthorized"));
        }
        if ("SERVICE_PROVIDER".equals(actor.getRole())) {
            return bookingRepository
                    .findByBookingIdAndQuotation_Provider_UserId(bookingId, actor.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Booking not found or unauthorized"));
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unauthorized");
    }

    private BigDecimal resolveAmount(Booking booking) {
        if (booking.getAgreedAmount() != null) {
            return booking.getAgreedAmount();
        }
        if (booking.getQuotation() != null && booking.getQuotation().getQuotedPrice() != null) {
            return booking.getQuotation().getQuotedPrice();
        }
        return BigDecimal.ZERO;
    }

    private PaymentResponse buildNotPaidSummary(Booking booking) {
        PaymentResponse dto = new PaymentResponse();
        dto.setBookingId(booking.getBookingId());
        dto.setBookingReference(booking.getBookingReference());
        dto.setGatewayProvider(gatewayProvider);
        dto.setAmount(resolveAmount(booking));
        dto.setCurrency(currency);
        dto.setPaymentStatus("NOT_PAID");
        dto.setGatewayConfigured(isGatewayConfigured());
        dto.setNote(isGatewayConfigured()
                ? "Ready for online payment."
                : "Gateway credentials not configured; payment remains unpaid.");
        return dto;
    }

    private PaymentResponse toResponse(Payment p) {
        PaymentResponse dto = new PaymentResponse();
        dto.setPaymentId(p.getPaymentId());
        dto.setBookingId(p.getBooking().getBookingId());
        dto.setBookingReference(p.getBooking().getBookingReference());
        dto.setTransactionReference(p.getTransactionReference());
        dto.setGatewayProvider(p.getGatewayProvider());
        dto.setGatewayOrderId(p.getGatewayOrderId());
        dto.setAmount(p.getAmount());
        dto.setCurrency(p.getCurrency());
        dto.setPaymentStatus(p.getPaymentStatus());
        dto.setGatewayConfigured(isGatewayConfigured());
        dto.setCreatedAt(p.getCreatedAt());
        dto.setUpdatedAt(p.getUpdatedAt());
        return dto;
    }
}

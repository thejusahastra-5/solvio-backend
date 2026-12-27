package com.solvio.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.dto.BookingResponse;
import com.solvio.entity.Booking;
import com.solvio.entity.Quotation;
import com.solvio.entity.ServiceRequest;
import com.solvio.entity.User;
import com.solvio.repository.BookingRepository;
import com.solvio.repository.QuotationRepository;
import com.solvio.repository.UserRepository;

@Service
public class BookingService {

    private static final Set<String> CANCELLABLE_STATUSES = Set.of("PENDING", "ACCEPTED", "CONFIRMED");

    private final BookingRepository bookingRepository;
    private final QuotationRepository quotationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final MarketplaceMapper mapper;

    public BookingService(
            BookingRepository bookingRepository,
            QuotationRepository quotationRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            MarketplaceMapper mapper) {

        this.bookingRepository = bookingRepository;
        this.quotationRepository = quotationRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    // Customer selects a quotation -> creates booking with PENDING status
    @Transactional
    public BookingResponse createBooking(
            Long quotationId,
            String authenticatedEmail) {

        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can create bookings");
        }

        Quotation quotation =
                quotationRepository.findById(quotationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Quotation not found"));

        ServiceRequest serviceRequest = quotation.getServiceRequest();

        if (!serviceRequest.getCustomer().getUserId().equals(customer.getUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to book this quotation");
        }

        if (!"OPEN".equals(serviceRequest.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This service request is no longer available for booking");
        }

        if (!"PENDING".equals(quotation.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This quotation is not available for booking");
        }

        if (bookingRepository.existsByQuotation_QuotationId(quotationId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This quotation is already booked");
        }

        Booking booking = new Booking();
        booking.setQuotation(quotation);
        booking.setBookingStatus("PENDING");
        booking.setAgreedAmount(quotation.getQuotedPrice());
        booking.setScheduledDate(serviceRequest.getPreferredDate());

        quotation.setStatus("ACCEPTED");
        serviceRequest.setStatus("BOOKED");

        // Mark other competing pending quotations on this request as DECLINED
        List<Quotation> requestQuotations =
                quotationRepository.findByServiceRequest_RequestId(serviceRequest.getRequestId());
        for (Quotation other : requestQuotations) {
            if (!other.getQuotationId().equals(quotationId) && "PENDING".equals(other.getStatus())) {
                other.setStatus("DECLINED");
                quotationRepository.save(other);
            }
        }

        quotationRepository.save(quotation);

        Booking savedBooking = bookingRepository.save(booking);

        notificationService.createNotification(
                customer,
                "Booking Created",
                "Your booking (" + savedBooking.getBookingReference() + ") has been submitted and is pending provider acceptance.",
                "BOOKING"
        );

        User provider = quotation.getProvider();
        notificationService.createNotification(
                provider,
                "New Booking Received",
                "A customer selected your quotation. Please accept or confirm booking " + savedBooking.getBookingReference() + ".",
                "BOOKING"
        );

        return mapper.toBookingResponse(savedBooking, customer.getRole());
    }

    // Customer or assigned provider cancels booking while PENDING / ACCEPTED / CONFIRMED
    @Transactional
    public BookingResponse cancelBooking(
            Long bookingId,
            String cancellationReason,
            String authenticatedEmail) {

        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (cancellationReason == null || cancellationReason.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Cancellation reason is required");
        }

        if (cancellationReason.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cancellation reason must not exceed 500 characters");
        }

        Booking booking = findAuthorizedBookingForModification(bookingId, user);

        if (!CANCELLABLE_STATUSES.contains(booking.getBookingStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only Pending, Accepted, or Confirmed bookings can be cancelled");
        }

        return performCancellation(booking, cancellationReason.trim(), user);
    }

    private BookingResponse performCancellation(Booking booking, String reason, User actor) {
        Quotation quotation = booking.getQuotation();
        ServiceRequest serviceRequest = quotation.getServiceRequest();

        booking.setBookingStatus("CANCELLED");
        booking.setCancellationReason(reason);
        booking.setCancelledAt(LocalDateTime.now());

        quotation.setStatus("CANCELLED");
        serviceRequest.setStatus("OPEN");

        // Reopen previously declined competing quotations so customer can re-select if desired
        List<Quotation> requestQuotations =
                quotationRepository.findByServiceRequest_RequestId(serviceRequest.getRequestId());
        for (Quotation other : requestQuotations) {
            if (!other.getQuotationId().equals(quotation.getQuotationId())
                    && "DECLINED".equals(other.getStatus())) {
                other.setStatus("PENDING");
                quotationRepository.save(other);
            }
        }

        quotationRepository.save(quotation);
        Booking savedBooking = bookingRepository.save(booking);

        User customer = serviceRequest.getCustomer();
        User provider = quotation.getProvider();

        notificationService.createNotification(
                customer,
                "Booking Cancelled",
                "Booking " + savedBooking.getBookingReference() + " was cancelled.",
                "BOOKING"
        );

        notificationService.createNotification(
                provider,
                "Booking Cancelled",
                "Booking " + savedBooking.getBookingReference() + " was cancelled.",
                "BOOKING"
        );

        return mapper.toBookingResponse(savedBooking, actor.getRole());
    }

    // Role-based booking status transition
    @Transactional
    public BookingResponse updateBookingStatus(
            Long bookingId,
            String targetStatusRaw,
            String reason,
            String authenticatedEmail) {

        User actor = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (targetStatusRaw == null || targetStatusRaw.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Target booking status is required");
        }

        String targetStatus = targetStatusRaw.trim().toUpperCase().replace(" ", "_");
        Booking booking = findAuthorizedBookingForModification(bookingId, actor);
        String currentStatus = booking.getBookingStatus().trim().toUpperCase();
        String role = actor.getRole();

        if ("CANCELLED".equals(targetStatus)) {
            if (!CANCELLABLE_STATUSES.contains(currentStatus)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cannot cancel a booking that is already " + currentStatus);
            }
            if (!"CUSTOMER".equals(role) && !"SERVICE_PROVIDER".equals(role) && !"ADMIN".equals(role)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Not authorized to cancel this booking");
            }
            String cleanReason = (reason == null || reason.isBlank())
                    ? "Cancelled by " + ("CUSTOMER".equals(role) ? "customer" : "provider")
                    : reason.trim();
            return performCancellation(booking, cleanReason, actor);
        }

        if (!"SERVICE_PROVIDER".equals(role) && !"ADMIN".equals(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the assigned service provider can advance booking progress");
        }

        boolean validTransition = switch (currentStatus) {
            case "PENDING" -> "ACCEPTED".equals(targetStatus) || "CONFIRMED".equals(targetStatus);
            case "ACCEPTED" -> "CONFIRMED".equals(targetStatus) || "IN_PROGRESS".equals(targetStatus);
            case "CONFIRMED" -> "IN_PROGRESS".equals(targetStatus) || "COMPLETED".equals(targetStatus);
            case "IN_PROGRESS" -> "COMPLETED".equals(targetStatus);
            default -> false;
        };

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + currentStatus + " to " + targetStatus);
        }

        booking.setBookingStatus(targetStatus);
        Booking saved = bookingRepository.save(booking);

        User customer = booking.getQuotation().getServiceRequest().getCustomer();
        notificationService.createNotification(
                customer,
                "Booking Status Updated",
                "Booking " + saved.getBookingReference() + " is now " + targetStatus.replace("_", " ") + ".",
                "BOOKING"
        );

        return mapper.toBookingResponse(saved, actor.getRole());
    }

    private Booking findAuthorizedBookingForModification(Long bookingId, User actor) {
        if ("CUSTOMER".equals(actor.getRole())) {
            return bookingRepository
                    .findByBookingIdAndQuotation_ServiceRequest_Customer_UserId(bookingId, actor.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.FORBIDDEN, "Booking not found or you are not authorized"));
        }
        if ("SERVICE_PROVIDER".equals(actor.getRole())) {
            return bookingRepository
                    .findByBookingIdAndQuotation_Provider_UserId(bookingId, actor.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.FORBIDDEN, "Booking not found or you are not authorized"));
        }
        if ("ADMIN".equals(actor.getRole())) {
            return bookingRepository.findById(bookingId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Booking not found"));
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You are not authorized to access this booking");
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long bookingId, String authenticatedEmail) {
        User actor = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));
        Booking booking = findAuthorizedBookingForModification(bookingId, actor);
        return mapper.toBookingResponse(booking, actor.getRole());
    }

    // Get all bookings of logged-in customer
    @Transactional(readOnly = true)
    public List<BookingResponse> getCustomerBookings(
            String authenticatedEmail) {

        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can view their bookings");
        }

        return bookingRepository
                .findByQuotation_ServiceRequest_Customer_UserId(customer.getUserId())
                .stream()
                .map(b -> mapper.toBookingResponse(b, customer.getRole()))
                .toList();
    }

    // Get all bookings assigned to logged-in provider
    @Transactional(readOnly = true)
    public List<BookingResponse> getProviderBookings(
            String authenticatedEmail) {

        User provider = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"SERVICE_PROVIDER".equals(provider.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only providers can view their assigned bookings");
        }

        return bookingRepository
                .findByQuotation_Provider_UserId(provider.getUserId())
                .stream()
                .map(b -> mapper.toBookingResponse(b, provider.getRole()))
                .toList();
    }

    // Provider marks own booking as completed (from CONFIRMED or IN_PROGRESS)
    @Transactional
    public BookingResponse completeBooking(
            Long bookingId,
            String authenticatedEmail) {

        return updateBookingStatus(bookingId, "COMPLETED", null, authenticatedEmail);
    }
}

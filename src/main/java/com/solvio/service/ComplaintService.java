package com.solvio.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.dto.ComplaintResponse;
import com.solvio.entity.Booking;
import com.solvio.entity.Complaint;
import com.solvio.entity.User;
import com.solvio.repository.BookingRepository;
import com.solvio.repository.ComplaintRepository;
import com.solvio.repository.UserRepository;

@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AdminAuditService auditService;

    public ComplaintService(
            ComplaintRepository complaintRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AdminAuditService auditService) {

        this.complaintRepository = complaintRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    private ComplaintResponse toResponse(Complaint c) {
        ComplaintResponse dto = new ComplaintResponse();
        dto.setComplaintId(c.getComplaintId());
        if (c.getBooking() != null) {
            Booking b = c.getBooking();
            dto.setBookingId(b.getBookingId());
            dto.setBookingReference(
                    b.getBookingReference() != null && !b.getBookingReference().isBlank()
                            ? b.getBookingReference()
                            : "BKG-" + b.getBookingId()
            );
            if (b.getQuotation() != null && b.getQuotation().getServiceRequest() != null) {
                dto.setRequestTitle(b.getQuotation().getServiceRequest().getRequestTitle());
            }
        }
        if (c.getCustomer() != null) {
            dto.setCustomerId(c.getCustomer().getUserId());
            dto.setCustomerName(c.getCustomer().getFullName());
            dto.setCustomerEmail(c.getCustomer().getEmail());
        }
        if (c.getProvider() != null) {
            dto.setProviderId(c.getProvider().getUserId());
            dto.setProviderName(c.getProvider().getFullName());
        }
        dto.setDescription(c.getDescription());
        dto.setStatus(c.getStatus());
        dto.setResolution(c.getResolution());
        dto.setCreatedAt(c.getCreatedAt());
        dto.setResolvedAt(c.getResolvedAt());
        return dto;
    }

    @Transactional
    public ComplaintResponse createComplaint(
            Long bookingId,
            String description,
            String authenticatedEmail) {

        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only customers can submit complaints");
        }

        if (description == null || description.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Complaint description is required");
        }

        if (description.length() > 1000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Complaint description cannot exceed 1000 characters");
        }

        Booking booking = bookingRepository
                .findByBookingIdAndQuotation_ServiceRequest_Customer_UserId(bookingId, customer.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Booking not found or you are not authorized"));

        Complaint complaint = new Complaint();
        complaint.setBooking(booking);
        complaint.setCustomer(customer);
        complaint.setProvider(booking.getQuotation().getProvider());
        complaint.setDescription(description.trim());
        complaint.setStatus("OPEN");

        Complaint savedComplaint = complaintRepository.save(complaint);

        notificationService.createNotification(
                customer,
                "Complaint Submitted",
                "Your complaint has been submitted successfully. Our admin team will review it.",
                "COMPLAINT"
        );

        return toResponse(savedComplaint);
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getCustomerComplaints(String authenticatedEmail) {
        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only customers can view their complaints");
        }

        return complaintRepository.findByCustomer_UserId(customer.getUserId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getProviderComplaints(String authenticatedEmail) {
        User provider = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!"SERVICE_PROVIDER".equals(provider.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only service providers can view complaints");
        }

        return complaintRepository.findByProvider_UserId(provider.getUserId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getAllComplaints() {
        return complaintRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getComplaintsByStatus(String status) {
        return complaintRepository.findByStatus(status.toUpperCase())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ComplaintResponse updateComplaintStatus(
            Long complaintId,
            String status,
            String resolution,
            String adminEmail) {

        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));

        if (status == null || !List.of("OPEN", "IN_PROGRESS", "RESOLVED", "REJECTED")
                .contains(status.toUpperCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid complaint status");
        }

        String updatedStatus = status.toUpperCase();

        if (resolution != null && resolution.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Resolution cannot exceed 500 characters");
        }

        if ("RESOLVED".equals(updatedStatus) && (resolution == null || resolution.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resolution details are required");
        }

        complaint.setStatus(updatedStatus);
        complaint.setResolution(resolution != null ? resolution.trim() : null);

        if ("RESOLVED".equals(updatedStatus)) {
            complaint.setResolvedAt(LocalDateTime.now());
        } else {
            complaint.setResolvedAt(null);
        }

        Complaint savedComplaint = complaintRepository.save(complaint);

        String notificationMessage = "Your complaint status has been updated to " + updatedStatus + ".";
        if (resolution != null && !resolution.isBlank()) {
            notificationMessage += " Resolution: " + resolution.trim();
        }

        notificationService.createNotification(
                complaint.getCustomer(),
                "Complaint Status Updated",
                notificationMessage,
                "COMPLAINT"
        );

        auditService.record(
                adminEmail,
                "COMPLAINT_" + updatedStatus,
                "COMPLAINT",
                savedComplaint.getComplaintId(),
                "Updated complaint #" + savedComplaint.getComplaintId() + " to " + updatedStatus
        );

        return toResponse(savedComplaint);
    }
}

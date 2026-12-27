package com.solvio.service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.solvio.dto.BookingResponse;
import com.solvio.dto.QuotationResponse;
import com.solvio.dto.ServiceRequestResponse;
import com.solvio.entity.Booking;
import com.solvio.entity.Quotation;
import com.solvio.entity.Review;
import com.solvio.entity.ServiceProvider;
import com.solvio.entity.ServiceRequest;
import com.solvio.entity.User;
import com.solvio.repository.QuotationRepository;
import com.solvio.repository.ReviewRepository;
import com.solvio.repository.ServiceProviderRepository;

@Component
public class MarketplaceMapper {

    private static final String SERVICE_SEPARATOR = "||";

    private final QuotationRepository quotationRepository;
    private final ServiceProviderRepository serviceProviderRepository;
    private final ReviewRepository reviewRepository;

    public MarketplaceMapper(
            QuotationRepository quotationRepository,
            ServiceProviderRepository serviceProviderRepository,
            ReviewRepository reviewRepository) {
        this.quotationRepository = quotationRepository;
        this.serviceProviderRepository = serviceProviderRepository;
        this.reviewRepository = reviewRepository;
    }

    public String encodeServices(List<String> services) {
        if (services == null || services.isEmpty()) {
            return null;
        }
        return services.stream()
                .map(s -> s == null ? "" : s.trim())
                .filter(s -> !s.isEmpty())
                .distinct()
                .reduce((a, b) -> a + SERVICE_SEPARATOR + b)
                .orElse(null);
    }

    public List<String> decodeServices(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        String regex = raw.contains(SERVICE_SEPARATOR) ? "\\|\\|" : ",";
        return Arrays.stream(raw.split(regex))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public ServiceRequestResponse.CustomerSummary toCustomerSummary(User customer) {
        if (customer == null) {
            return null;
        }
        ServiceRequestResponse.CustomerSummary summary = new ServiceRequestResponse.CustomerSummary();
        summary.setUserId(customer.getUserId());
        summary.setFullName(customer.getFullName());
        summary.setEmail(customer.getEmail());
        summary.setPhone(customer.getPhone());
        summary.setCity(customer.getCity());
        return summary;
    }

    public QuotationResponse.ProviderSummary toProviderSummary(User providerUser) {
        if (providerUser == null) {
            return null;
        }
        QuotationResponse.ProviderSummary summary = new QuotationResponse.ProviderSummary();
        summary.setUserId(providerUser.getUserId());
        summary.setFullName(providerUser.getFullName());
        summary.setEmail(providerUser.getEmail());
        summary.setPhone(providerUser.getPhone());
        summary.setCity(providerUser.getCity());

        ServiceProvider profile = serviceProviderRepository.findByUserUserId(providerUser.getUserId());
        if (profile != null) {
            summary.setProviderProfileId(profile.getProviderId());
            summary.setBusinessName(profile.getBusinessName());
            summary.setServiceDescription(profile.getServiceDescription());
            summary.setExperienceYears(profile.getExperienceYears());
            summary.setServiceLocation(profile.getServiceLocation());
            summary.setAvailabilityStatus(profile.getAvailabilityStatus());
            summary.setVerificationStatus(profile.getVerificationStatus());
        } else {
            summary.setBusinessName(providerUser.getFullName());
            summary.setServiceLocation(providerUser.getCity());
            summary.setAvailabilityStatus("AVAILABLE");
            summary.setVerificationStatus("PENDING");
        }

        List<Review> reviews = reviewRepository.findByProvider_UserId(providerUser.getUserId());
        summary.setReviewCount(reviews.size());
        double avg = reviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);
        summary.setAverageRating(Math.round(avg * 10.0) / 10.0);

        List<QuotationResponse.ReviewSummary> reviewSummaries = reviews.stream()
                .limit(5)
                .map(r -> {
                    QuotationResponse.ReviewSummary rs = new QuotationResponse.ReviewSummary();
                    rs.setReviewId(r.getReviewId());
                    rs.setRating(r.getRating());
                    rs.setComment(r.getComment());
                    rs.setCustomerName(r.getCustomer() != null ? r.getCustomer().getFullName() : "Customer");
                    rs.setCreatedAt(r.getCreatedAt());
                    return rs;
                })
                .toList();
        summary.setReviews(reviewSummaries);

        return summary;
    }

    public ServiceRequestResponse toServiceRequestResponse(ServiceRequest sr, Long viewerProviderUserId) {
        ServiceRequestResponse dto = new ServiceRequestResponse();
        dto.setRequestId(sr.getRequestId());
        dto.setReferenceCode(
                sr.getReferenceCode() != null && !sr.getReferenceCode().isBlank()
                        ? sr.getReferenceCode()
                        : "REQ-" + sr.getRequestId()
        );
        if (sr.getCategory() != null) {
            dto.setCategoryId(sr.getCategory().getCategoryId());
            dto.setCategoryName(sr.getCategory().getCategoryName());
        }
        dto.setSelectedServices(decodeServices(sr.getSelectedServices()));
        dto.setRequestTitle(sr.getRequestTitle());
        dto.setDescription(sr.getDescription());
        dto.setCity(sr.getCity());
        dto.setAddress(sr.getAddress());
        dto.setMinBudget(sr.getMinBudget());
        dto.setMaxBudget(sr.getMaxBudget());
        dto.setPreferredDate(sr.getPreferredDate());
        dto.setStatus(sr.getStatus());
        dto.setCreatedAt(sr.getCreatedAt());
        dto.setUpdatedAt(sr.getUpdatedAt());
        dto.setCustomer(toCustomerSummary(sr.getCustomer()));
        dto.setQuotationCount(quotationRepository.countByServiceRequest_RequestId(sr.getRequestId()));

        if (viewerProviderUserId != null) {
            boolean quoted = quotationRepository
                    .findByServiceRequest_RequestIdAndProvider_UserId(sr.getRequestId(), viewerProviderUserId)
                    .stream()
                    .anyMatch(q -> !"CANCELLED".equalsIgnoreCase(q.getStatus()));
            dto.setAlreadyQuotedByMe(quoted);
        }

        return dto;
    }

    public QuotationResponse toQuotationResponse(Quotation q) {
        QuotationResponse dto = new QuotationResponse();
        dto.setQuotationId(q.getQuotationId());
        ServiceRequest sr = q.getServiceRequest();
        if (sr != null) {
            dto.setRequestId(sr.getRequestId());
            dto.setRequestReferenceCode(
                    sr.getReferenceCode() != null && !sr.getReferenceCode().isBlank()
                            ? sr.getReferenceCode()
                            : "REQ-" + sr.getRequestId()
            );
            dto.setRequestTitle(sr.getRequestTitle());
            dto.setRequestStatus(sr.getStatus());
            dto.setCategoryName(sr.getCategory() != null ? sr.getCategory().getCategoryName() : null);
            dto.setSelectedServices(decodeServices(sr.getSelectedServices()));
            dto.setCity(sr.getCity());
            dto.setPreferredDate(sr.getPreferredDate());
        }
        dto.setQuotedPrice(q.getQuotedPrice());
        dto.setDescription(q.getDescription());
        dto.setEstimatedDays(q.getEstimatedDays());
        dto.setEstimatedCompletionTime(
                q.getEstimatedCompletionTime() != null && !q.getEstimatedCompletionTime().isBlank()
                        ? q.getEstimatedCompletionTime()
                        : (q.getEstimatedDays() + (q.getEstimatedDays() == 1 ? " day" : " days"))
        );
        dto.setAdditionalNotes(q.getAdditionalNotes());
        dto.setStatus(q.getStatus());
        dto.setCreatedAt(q.getCreatedAt());
        dto.setProvider(toProviderSummary(q.getProvider()));
        return dto;
    }

    public BookingResponse toBookingResponse(Booking b, String viewerRole) {
        BookingResponse dto = new BookingResponse();
        dto.setBookingId(b.getBookingId());
        dto.setBookingReference(
                b.getBookingReference() != null && !b.getBookingReference().isBlank()
                        ? b.getBookingReference()
                        : "BKG-" + b.getBookingId()
        );
        dto.setBookingStatus(b.getBookingStatus());
        dto.setBookingDate(b.getBookingDate());
        dto.setUpdatedAt(b.getUpdatedAt());
        dto.setCancellationReason(b.getCancellationReason());
        dto.setCancelledAt(b.getCancelledAt());
        dto.setHasReview(reviewRepository.existsByBooking_BookingId(b.getBookingId()));

        Quotation q = b.getQuotation();
        if (q != null) {
            dto.setQuotationId(q.getQuotationId());
            dto.setAgreedAmount(b.getAgreedAmount() != null ? b.getAgreedAmount() : q.getQuotedPrice());
            dto.setEstimatedDays(q.getEstimatedDays());
            dto.setEstimatedCompletionTime(
                    q.getEstimatedCompletionTime() != null && !q.getEstimatedCompletionTime().isBlank()
                            ? q.getEstimatedCompletionTime()
                            : (q.getEstimatedDays() + (q.getEstimatedDays() == 1 ? " day" : " days"))
            );
            dto.setQuotationDescription(q.getDescription());
            dto.setAdditionalNotes(q.getAdditionalNotes());
            dto.setProvider(toProviderSummary(q.getProvider()));

            ServiceRequest sr = q.getServiceRequest();
            if (sr != null) {
                dto.setRequestId(sr.getRequestId());
                dto.setRequestReferenceCode(
                        sr.getReferenceCode() != null && !sr.getReferenceCode().isBlank()
                                ? sr.getReferenceCode()
                                : "REQ-" + sr.getRequestId()
                );
                dto.setRequestTitle(sr.getRequestTitle());
                dto.setRequestDescription(sr.getDescription());
                dto.setSelectedServices(decodeServices(sr.getSelectedServices()));
                dto.setCity(sr.getCity());
                dto.setAddress(sr.getAddress());
                dto.setScheduledDate(b.getScheduledDate() != null ? b.getScheduledDate() : sr.getPreferredDate());
                if (sr.getCategory() != null) {
                    dto.setCategoryId(sr.getCategory().getCategoryId());
                    dto.setCategoryName(sr.getCategory().getCategoryName());
                }
                dto.setCustomer(toCustomerSummary(sr.getCustomer()));
            }
        }

        dto.setAllowedActions(computeAllowedActions(b.getBookingStatus(), viewerRole));
        return dto;
    }

    private List<String> computeAllowedActions(String status, String role) {
        if (status == null || role == null) {
            return Collections.emptyList();
        }
        String normalizedStatus = status.trim().toUpperCase();
        String normalizedRole = role.trim().toUpperCase();

        if ("SERVICE_PROVIDER".equals(normalizedRole)) {
            return switch (normalizedStatus) {
                case "PENDING" -> List.of("ACCEPTED", "CONFIRMED", "CANCELLED");
                case "ACCEPTED" -> List.of("CONFIRMED", "IN_PROGRESS", "CANCELLED");
                case "CONFIRMED" -> List.of("IN_PROGRESS", "COMPLETED", "CANCELLED");
                case "IN_PROGRESS" -> List.of("COMPLETED");
                default -> Collections.emptyList();
            };
        }

        if ("CUSTOMER".equals(normalizedRole)) {
            return switch (normalizedStatus) {
                case "PENDING", "ACCEPTED", "CONFIRMED" -> List.of("CANCELLED");
                default -> Collections.emptyList();
            };
        }

        return Collections.emptyList();
    }
}

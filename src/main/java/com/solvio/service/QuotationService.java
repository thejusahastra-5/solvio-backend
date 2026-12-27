package com.solvio.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.dto.QuotationRequest;
import com.solvio.dto.QuotationResponse;
import com.solvio.entity.Quotation;
import com.solvio.entity.ServiceRequest;
import com.solvio.entity.User;
import com.solvio.repository.QuotationRepository;
import com.solvio.repository.ServiceRequestRepository;
import com.solvio.repository.UserRepository;

@Service
public class QuotationService {

    private final QuotationRepository quotationRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final MarketplaceMapper mapper;

    public QuotationService(
            QuotationRepository quotationRepository,
            ServiceRequestRepository serviceRequestRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            MarketplaceMapper mapper) {

        this.quotationRepository = quotationRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    // Create a new quotation
    @Transactional
    public QuotationResponse createQuotation(
            QuotationRequest request,
            String authenticatedEmail) {

        User provider = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"SERVICE_PROVIDER".equals(provider.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can submit quotations");
        }

        if (!Boolean.TRUE.equals(provider.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Inactive providers cannot submit quotations");
        }

        ServiceRequest serviceRequest =
                serviceRequestRepository.findById(request.getRequestId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Service request not found"));

        if (!"OPEN".equals(serviceRequest.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quotation cannot be submitted for a closed request");
        }

        List<Quotation> existingQuotations =
                quotationRepository
                .findByServiceRequest_RequestIdAndProvider_UserId(
                        request.getRequestId(),
                        provider.getUserId());

        boolean hasActiveQuotation = existingQuotations.stream()
                .anyMatch(quotation -> !"CANCELLED".equals(quotation.getStatus()));

        if (hasActiveQuotation) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already submitted an active quotation for this request");
        }

        Quotation quotation = new Quotation();
        quotation.setServiceRequest(serviceRequest);
        quotation.setProvider(provider);
        quotation.setQuotedPrice(request.getQuotedPrice());
        quotation.setDescription(request.getDescription().trim());
        quotation.setEstimatedDays(request.getEstimatedDays());
        quotation.setEstimatedCompletionTime(
                request.getEstimatedCompletionTime() != null && !request.getEstimatedCompletionTime().isBlank()
                        ? request.getEstimatedCompletionTime().trim()
                        : (request.getEstimatedDays() + (request.getEstimatedDays() == 1 ? " day" : " days"))
        );
        quotation.setAdditionalNotes(
                request.getAdditionalNotes() != null && !request.getAdditionalNotes().isBlank()
                        ? request.getAdditionalNotes().trim()
                        : null
        );
        quotation.setStatus("PENDING");

        Quotation savedQuotation = quotationRepository.save(quotation);

        User customer = serviceRequest.getCustomer();
        notificationService.createNotification(
                customer,
                "New Quotation Received",
                "A service provider has submitted a quotation for your service request.",
                "QUOTATION"
        );

        return mapper.toQuotationResponse(savedQuotation);
    }

    // Get quotations for customer's own service request
    @Transactional(readOnly = true)
    public List<QuotationResponse> getQuotationsByRequest(
            Long requestId,
            String authenticatedEmail) {

        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can view request quotations");
        }

        ServiceRequest serviceRequest =
                serviceRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Service request not found"));

        if (!serviceRequest.getCustomer().getUserId().equals(customer.getUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to view these quotations");
        }

        return quotationRepository
                .findByServiceRequest_RequestIdOrderByCreatedAtDesc(requestId)
                .stream()
                .map(mapper::toQuotationResponse)
                .toList();
    }

    // Get all quotations received across all of a customer's requests
    @Transactional(readOnly = true)
    public List<QuotationResponse> getReceivedQuotations(String authenticatedEmail) {
        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can view received quotations");
        }

        return quotationRepository
                .findByServiceRequest_Customer_UserIdOrderByCreatedAtDesc(customer.getUserId())
                .stream()
                .map(mapper::toQuotationResponse)
                .toList();
    }

    // Get quotations submitted by logged-in provider
    @Transactional(readOnly = true)
    public List<QuotationResponse> getMyQuotations(String authenticatedEmail) {

        User provider = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"SERVICE_PROVIDER".equals(provider.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can view their quotations");
        }

        return quotationRepository
                .findByProvider_UserIdOrderByCreatedAtDesc(provider.getUserId())
                .stream()
                .map(mapper::toQuotationResponse)
                .toList();
    }

    // Customer declines/rejects a pending quotation on their own service request
    @Transactional
    public QuotationResponse rejectQuotation(Long quotationId, String authenticatedEmail) {
        User customer = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can reject quotations");
        }

        Quotation quotation = quotationRepository.findById(quotationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Quotation not found"));

        ServiceRequest sr = quotation.getServiceRequest();
        if (!sr.getCustomer().getUserId().equals(customer.getUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to manage this quotation");
        }

        if (!"PENDING".equalsIgnoreCase(quotation.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only pending quotations can be rejected");
        }

        quotation.setStatus("DECLINED");
        Quotation saved = quotationRepository.save(quotation);

        notificationService.createNotification(
                quotation.getProvider(),
                "Quotation Declined",
                "A customer declined your quotation for " + sr.getRequestTitle() + ".",
                "QUOTATION"
        );

        return mapper.toQuotationResponse(saved);
    }
}

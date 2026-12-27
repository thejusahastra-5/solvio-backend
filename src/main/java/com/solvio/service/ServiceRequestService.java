package com.solvio.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.dto.ServiceRequestDTO;
import com.solvio.dto.ServiceRequestResponse;
import com.solvio.entity.Category;
import com.solvio.entity.ServiceRequest;
import com.solvio.entity.User;
import com.solvio.repository.CategoryRepository;
import com.solvio.repository.QuotationRepository;
import com.solvio.repository.ServiceRequestRepository;
import com.solvio.repository.UserRepository;

@Service
public class ServiceRequestService {

    private final ServiceRequestRepository serviceRequestRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final QuotationRepository quotationRepository;
    private final MarketplaceMapper mapper;

    public ServiceRequestService(
            ServiceRequestRepository serviceRequestRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            QuotationRepository quotationRepository,
            MarketplaceMapper mapper) {

        this.serviceRequestRepository = serviceRequestRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.quotationRepository = quotationRepository;
        this.mapper = mapper;
    }

    @Transactional
    public ServiceRequestResponse createRequest(ServiceRequestDTO dto, String customerEmail) {

        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can create service requests");
        }

        if (!Boolean.TRUE.equals(customer.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Inactive customers cannot create requests");
        }

        Category category = resolveCategory(dto);

        BigDecimal minBudget = dto.getMinBudget();
        BigDecimal maxBudget = dto.getMaxBudget();

        if (minBudget != null && maxBudget != null
                && minBudget.compareTo(maxBudget) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum budget cannot be greater than maximum budget");
        }

        String encodedServices = mapper.encodeServices(dto.getSelectedServices());
        if (encodedServices == null || encodedServices.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select at least one service");
        }

        ServiceRequest request = new ServiceRequest();
        request.setCustomer(customer);
        request.setCategory(category);
        request.setSelectedServices(encodedServices);
        request.setRequestTitle(dto.getRequestTitle().trim());
        request.setDescription(dto.getDescription().trim());
        request.setCity(dto.getCity().trim());
        request.setAddress(dto.getAddress() != null ? dto.getAddress().trim() : null);
        request.setMinBudget(minBudget);
        request.setMaxBudget(maxBudget);
        request.setPreferredDate(dto.getPreferredDate());
        request.setStatus("OPEN");

        ServiceRequest saved = serviceRequestRepository.save(request);
        return mapper.toServiceRequestResponse(saved, null);
    }

    private Category resolveCategory(ServiceRequestDTO dto) {
        if (dto.getCategoryId() != null) {
            return categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Category not found"));
        }
        if (dto.getCategoryName() != null && !dto.getCategoryName().isBlank()) {
            return categoryRepository.findByCategoryName(dto.getCategoryName().trim())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Category not found"));
        }
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Category ID or category name is required");
    }

    @Transactional(readOnly = true)
    public List<ServiceRequestResponse> getCustomerRequests(String customerEmail) {

        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        return serviceRequestRepository
                .findByCustomerUserIdOrderByCreatedAtDesc(customer.getUserId())
                .stream()
                .map(sr -> mapper.toServiceRequestResponse(sr, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceRequestResponse> getAvailableRequestsForProvider(String providerEmail) {
        User provider = userRepository.findByEmail(providerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Provider not found"));

        if (!"SERVICE_PROVIDER".equals(provider.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can browse available requests");
        }

        return serviceRequestRepository
                .findByStatusOrderByCreatedAtDesc("OPEN")
                .stream()
                .map(sr -> mapper.toServiceRequestResponse(sr, provider.getUserId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceRequestResponse getRequestDetails(Long requestId, String authenticatedEmail) {
        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        ServiceRequest sr = serviceRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Service request not found"));

        String role = user.getRole();

        if ("ADMIN".equals(role)) {
            return mapper.toServiceRequestResponse(sr, null);
        }

        if ("CUSTOMER".equals(role)) {
            if (!sr.getCustomer().getUserId().equals(user.getUserId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not authorized to view this service request");
            }
            return mapper.toServiceRequestResponse(sr, null);
        }

        if ("SERVICE_PROVIDER".equals(role)) {
            boolean hasQuoted = !quotationRepository
                    .findByServiceRequest_RequestIdAndProvider_UserId(requestId, user.getUserId())
                    .isEmpty();
            if (!"OPEN".equalsIgnoreCase(sr.getStatus()) && !hasQuoted) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This closed request is not accessible");
            }
            return mapper.toServiceRequestResponse(sr, user.getUserId());
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not authorized to view this service request");
    }

    @Transactional(readOnly = true)
    public List<ServiceRequestResponse> getAllRequests() {
        return serviceRequestRepository.findAll()
                .stream()
                .map(sr -> mapper.toServiceRequestResponse(sr, null))
                .toList();
    }
}

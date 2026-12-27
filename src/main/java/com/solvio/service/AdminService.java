package com.solvio.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.dto.AdminAnalyticsResponse;
import com.solvio.dto.AdminDashboardResponse;
import com.solvio.dto.AdminUserDetailResponse;
import com.solvio.dto.AdminUserResponse;
import com.solvio.dto.BookingResponse;
import com.solvio.dto.PagedResponse;
import com.solvio.dto.ReviewResponse;
import com.solvio.entity.Booking;
import com.solvio.entity.Category;
import com.solvio.entity.Review;
import com.solvio.entity.ServiceRequest;
import com.solvio.entity.User;
import com.solvio.repository.BookingRepository;
import com.solvio.repository.CategoryRepository;
import com.solvio.repository.ComplaintRepository;
import com.solvio.repository.ListingRepository;
import com.solvio.repository.QuotationRepository;
import com.solvio.repository.ReviewRepository;
import com.solvio.repository.ServiceRequestRepository;
import com.solvio.repository.UserRepository;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final QuotationRepository quotationRepository;
    private final BookingRepository bookingRepository;
    private final CategoryRepository categoryRepository;
    private final ComplaintRepository complaintRepository;
    private final ReviewRepository reviewRepository;
    private final ListingRepository listingRepository;
    private final MarketplaceMapper mapper;
    private final AdminAuditService auditService;

    public AdminService(
            UserRepository userRepository,
            ServiceRequestRepository serviceRequestRepository,
            QuotationRepository quotationRepository,
            BookingRepository bookingRepository,
            CategoryRepository categoryRepository,
            ComplaintRepository complaintRepository,
            ReviewRepository reviewRepository,
            ListingRepository listingRepository,
            MarketplaceMapper mapper,
            AdminAuditService auditService) {

        this.userRepository = userRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.quotationRepository = quotationRepository;
        this.bookingRepository = bookingRepository;
        this.categoryRepository = categoryRepository;
        this.complaintRepository = complaintRepository;
        this.reviewRepository = reviewRepository;
        this.listingRepository = listingRepository;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    private AdminUserResponse convertToResponse(User user) {
        return new AdminUserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getCity(),
                user.getIsActive(),
                user.getCreatedAt()
        );
    }

    public AdminDashboardResponse getDashboardStatistics() {
        long totalUsers = userRepository.count();
        long totalCustomers = userRepository.countByRole("CUSTOMER");
        long totalServiceProviders = userRepository.countByRole("SERVICE_PROVIDER");
        long totalSellers = userRepository.countByRole("SELLER");
        long totalAdmins = userRepository.countByRole("ADMIN");
        long activeUsers = userRepository.countByIsActiveTrue();
        long inactiveUsers = userRepository.countByIsActiveFalse();

        return new AdminDashboardResponse(
                totalUsers,
                totalCustomers,
                totalServiceProviders,
                totalSellers,
                totalAdmins,
                activeUsers,
                inactiveUsers
        );
    }

    @Transactional(readOnly = true)
    public AdminAnalyticsResponse getAnalytics() {
        AdminAnalyticsResponse res = new AdminAnalyticsResponse();

        res.setTotalUsers(userRepository.count());
        res.setTotalCustomers(userRepository.countByRole("CUSTOMER"));
        res.setTotalServiceProviders(userRepository.countByRole("SERVICE_PROVIDER"));
        res.setTotalSellers(userRepository.countByRole("SELLER"));
        res.setTotalOwners(userRepository.countByRole("OWNER"));
        res.setTotalAdmins(userRepository.countByRole("ADMIN"));
        res.setTotalListings(listingRepository.count());
        res.setActiveUsers(userRepository.countByIsActiveTrue());
        res.setInactiveUsers(userRepository.countByIsActiveFalse());

        res.setTotalRequests(serviceRequestRepository.count());
        res.setOpenRequests(serviceRequestRepository.countByStatus("OPEN"));
        res.setBookedRequests(serviceRequestRepository.countByStatus("BOOKED"));

        List<Booking> allBookings = bookingRepository.findAllByOrderByBookingDateDesc();
        res.setTotalBookings(allBookings.size());
        long pending = allBookings.stream().filter(b -> "PENDING".equalsIgnoreCase(b.getBookingStatus())).count();
        long accepted = allBookings.stream().filter(b -> "ACCEPTED".equalsIgnoreCase(b.getBookingStatus())).count();
        long confirmed = allBookings.stream().filter(b -> "CONFIRMED".equalsIgnoreCase(b.getBookingStatus())).count();
        long inProgress = allBookings.stream().filter(b -> "IN_PROGRESS".equalsIgnoreCase(b.getBookingStatus())).count();
        long completed = allBookings.stream().filter(b -> "COMPLETED".equalsIgnoreCase(b.getBookingStatus())).count();
        long cancelled = allBookings.stream().filter(b -> "CANCELLED".equalsIgnoreCase(b.getBookingStatus())).count();

        res.setPendingBookings(pending);
        res.setAcceptedBookings(accepted);
        res.setConfirmedBookings(confirmed);
        res.setInProgressBookings(inProgress);
        res.setActiveBookings(pending + accepted + confirmed + inProgress);
        res.setCompletedBookings(completed);
        res.setCancelledBookings(cancelled);

        BigDecimal completedVolume = allBookings.stream()
                .filter(b -> "COMPLETED".equalsIgnoreCase(b.getBookingStatus()))
                .map(b -> {
                    if (b.getAgreedAmount() != null) return b.getAgreedAmount();
                    if (b.getQuotation() != null && b.getQuotation().getQuotedPrice() != null) {
                        return b.getQuotation().getQuotedPrice();
                    }
                    return BigDecimal.ZERO;
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        res.setCompletedBookingVolume(completedVolume);

        res.setTotalQuotations(quotationRepository.count());
        res.setTotalComplaints(complaintRepository.count());
        res.setOpenComplaints(complaintRepository.findByStatus("OPEN").size());

        List<Category> allCategories = categoryRepository.findAll();
        List<AdminAnalyticsResponse.CategoryStat> catStats = allCategories.stream()
                .map(cat -> new AdminAnalyticsResponse.CategoryStat(
                        cat.getCategoryId(),
                        cat.getCategoryName(),
                        serviceRequestRepository.countByCategoryCategoryId(cat.getCategoryId())
                ))
                .sorted(Comparator.comparingLong(AdminAnalyticsResponse.CategoryStat::getRequestCount).reversed())
                .toList();
        res.setPopularCategories(catStats);

        List<AdminAnalyticsResponse.ActivityItem> activity = new ArrayList<>();
        for (User u : userRepository.findTop10ByOrderByCreatedAtDesc()) {
            activity.add(new AdminAnalyticsResponse.ActivityItem(
                    "USER",
                    u.getFullName(),
                    "Registered as " + u.getRole(),
                    Boolean.TRUE.equals(u.getIsActive()) ? "ACTIVE" : "INACTIVE",
                    u.getCreatedAt()
            ));
        }
        for (ServiceRequest sr : serviceRequestRepository.findAllByOrderByCreatedAtDesc().stream().limit(6).toList()) {
            activity.add(new AdminAnalyticsResponse.ActivityItem(
                    "REQUEST",
                    sr.getRequestTitle(),
                    (sr.getReferenceCode() != null ? sr.getReferenceCode() : "REQ-" + sr.getRequestId())
                            + " • " + sr.getCity(),
                    sr.getStatus(),
                    sr.getCreatedAt()
            ));
        }
        for (Booking b : allBookings.stream().limit(6).toList()) {
            activity.add(new AdminAnalyticsResponse.ActivityItem(
                    "BOOKING",
                    b.getBookingReference() != null ? b.getBookingReference() : "BKG-" + b.getBookingId(),
                    b.getQuotation() != null && b.getQuotation().getServiceRequest() != null
                            ? b.getQuotation().getServiceRequest().getRequestTitle()
                            : "Service Booking",
                    b.getBookingStatus(),
                    b.getBookingDate()
            ));
        }

        activity.sort((a, b) -> {
            if (a.getTimestamp() == null && b.getTimestamp() == null) return 0;
            if (a.getTimestamp() == null) return 1;
            if (b.getTimestamp() == null) return -1;
            return b.getTimestamp().compareTo(a.getTimestamp());
        });
        res.setRecentActivity(activity.stream().limit(12).toList());

        return res;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminUserResponse> getUsersPaged(
            String role,
            String status,
            String search,
            int page,
            int size) {

        String normalizedRole = (role == null || role.isBlank() || "ALL".equalsIgnoreCase(role))
                ? null
                : role.trim().toUpperCase();

        Boolean isActiveFilter = null;
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            if ("ACTIVE".equalsIgnoreCase(status)) {
                isActiveFilter = Boolean.TRUE;
            } else if ("INACTIVE".equalsIgnoreCase(status)) {
                isActiveFilter = Boolean.FALSE;
            }
        }

        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);

        Page<User> result = userRepository.searchUsers(
                normalizedRole,
                isActiveFilter,
                normalizedSearch,
                PageRequest.of(safePage, safeSize)
        );

        List<AdminUserResponse> items = result.getContent()
                .stream()
                .map(this::convertToResponse)
                .toList();

        return new PagedResponse<>(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    public List<AdminUserResponse> searchUsersByName(String name) {
        return userRepository.findByFullNameContainingIgnoreCase(name)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    public List<AdminUserResponse> searchUsersByEmail(String email) {
        return userRepository.findByEmailContainingIgnoreCase(email)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    public AdminUserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return convertToResponse(user);
    }

    @Transactional(readOnly = true)
    public AdminUserDetailResponse getUserDetails(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        AdminUserDetailResponse detail = new AdminUserDetailResponse();
        detail.setUserId(user.getUserId());
        detail.setFullName(user.getFullName());
        detail.setEmail(user.getEmail());
        detail.setPhone(user.getPhone());
        detail.setRole(user.getRole());
        detail.setAddress(user.getAddress());
        detail.setCity(user.getCity());
        detail.setState(user.getState());
        detail.setPincode(user.getPincode());
        detail.setAuthProvider(user.getAuthProvider());
        detail.setIsActive(user.getIsActive());
        detail.setCreatedAt(user.getCreatedAt());

        String role = user.getRole();
        if ("CUSTOMER".equalsIgnoreCase(role)) {
            detail.setRequests(
                    serviceRequestRepository.findByCustomerUserIdOrderByCreatedAtDesc(userId)
                            .stream()
                            .map(sr -> mapper.toServiceRequestResponse(sr, null))
                            .toList()
            );
            detail.setBookings(
                    bookingRepository.findByQuotation_ServiceRequest_Customer_UserId(userId)
                            .stream()
                            .map(b -> mapper.toBookingResponse(b, "ADMIN"))
                            .toList()
            );
            detail.setReviews(toReviewResponses(reviewRepository.findByCustomer_UserId(userId)));
        } else if ("SERVICE_PROVIDER".equalsIgnoreCase(role)) {
            detail.setProviderProfile(mapper.toProviderSummary(user));
            detail.setQuotations(
                    quotationRepository.findByProvider_UserIdOrderByCreatedAtDesc(userId)
                            .stream()
                            .map(mapper::toQuotationResponse)
                            .toList()
            );
            detail.setBookings(
                    bookingRepository.findByQuotation_Provider_UserId(userId)
                            .stream()
                            .map(b -> mapper.toBookingResponse(b, "ADMIN"))
                            .toList()
            );
            detail.setReviews(toReviewResponses(reviewRepository.findByProvider_UserId(userId)));
        }

        return detail;
    }

    private List<ReviewResponse> toReviewResponses(List<Review> list) {
        return list.stream().map(r -> {
            ReviewResponse rr = new ReviewResponse();
            rr.setReviewId(r.getReviewId());
            rr.setBookingId(r.getBooking() != null ? r.getBooking().getBookingId() : null);
            if (r.getProvider() != null) {
                rr.setProviderId(r.getProvider().getUserId());
                rr.setProviderName(r.getProvider().getFullName());
            }
            if (r.getCustomer() != null) {
                rr.setCustomerId(r.getCustomer().getUserId());
                rr.setCustomerName(r.getCustomer().getFullName());
            }
            rr.setRating(r.getRating());
            rr.setComment(r.getComment());
            rr.setCreatedAt(r.getCreatedAt());
            return rr;
        }).toList();
    }

    private void preventSelfModification(User user, String adminEmail) {
        if (user.getEmail().equalsIgnoreCase(adminEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Admin cannot modify their own account through this API"
            );
        }
    }

    private long countActiveAdmins() {
        return userRepository.findAll()
                .stream()
                .filter(user -> "ADMIN".equals(user.getRole()))
                .filter(user -> Boolean.TRUE.equals(user.getIsActive()))
                .count();
    }

    @Transactional
    public AdminUserResponse updateUserStatus(
            Long userId,
            Boolean isActive,
            String adminEmail) {

        if (isActive == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account status is required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        preventSelfModification(user, adminEmail);

        if (!isActive
                && "ADMIN".equals(user.getRole())
                && Boolean.TRUE.equals(user.getIsActive())
                && countActiveAdmins() <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot deactivate the last active admin account"
            );
        }

        user.setIsActive(isActive);
        User saved = userRepository.save(user);

        auditService.record(
                adminEmail,
                isActive ? "USER_ACTIVATED" : "USER_DEACTIVATED",
                "USER",
                saved.getUserId(),
                (isActive ? "Activated " : "Deactivated ") + saved.getEmail() + " (" + saved.getRole() + ")"
        );

        return convertToResponse(saved);
    }

    @Transactional
    public AdminUserResponse updateUserRole(
            Long userId,
            String role,
            String adminEmail) {

        if (role == null || role.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User role is required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        preventSelfModification(user, adminEmail);

        String normalizedRole = role.trim().toUpperCase();

        if (!normalizedRole.equals("CUSTOMER")
                && !normalizedRole.equals("SERVICE_PROVIDER")
                && !normalizedRole.equals("ADMIN")
                && !normalizedRole.equals("SELLER")
                && !normalizedRole.equals("OWNER")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid user role");
        }

        if ("ADMIN".equals(user.getRole())
                && !"ADMIN".equals(normalizedRole)
                && Boolean.TRUE.equals(user.getIsActive())
                && countActiveAdmins() <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot change the role of the last active admin"
            );
        }

        String previousRole = user.getRole();
        user.setRole(normalizedRole);
        User saved = userRepository.save(user);

        auditService.record(
                adminEmail,
                "USER_ROLE_CHANGED",
                "USER",
                saved.getUserId(),
                "Changed role for " + saved.getEmail() + " from " + previousRole + " to " + normalizedRole
        );

        return convertToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAllByOrderByBookingDateDesc()
                .stream()
                .map(b -> mapper.toBookingResponse(b, "ADMIN"))
                .toList();
    }
}

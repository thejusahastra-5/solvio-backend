package com.solvio.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AdminAnalyticsResponse {

    private long totalUsers;
    private long totalCustomers;
    private long totalServiceProviders;
    private long totalSellers;
    private long totalOwners;
    private long totalAdmins;
    private long totalListings;
    private long activeUsers;
    private long inactiveUsers;

    private long totalRequests;
    private long openRequests;
    private long bookedRequests;

    private long totalBookings;
    private long pendingBookings;
    private long acceptedBookings;
    private long confirmedBookings;
    private long inProgressBookings;
    private long activeBookings;
    private long completedBookings;
    private long cancelledBookings;
    private BigDecimal completedBookingVolume;

    private long totalQuotations;
    private long totalComplaints;
    private long openComplaints;

    private List<CategoryStat> popularCategories;
    private List<ActivityItem> recentActivity;

    public static class CategoryStat {
        private Long categoryId;
        private String categoryName;
        private long requestCount;

        public CategoryStat() {
        }

        public CategoryStat(Long categoryId, String categoryName, long requestCount) {
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.requestCount = requestCount;
        }

        public Long getCategoryId() {
            return categoryId;
        }

        public void setCategoryId(Long categoryId) {
            this.categoryId = categoryId;
        }

        public String getCategoryName() {
            return categoryName;
        }

        public void setCategoryName(String categoryName) {
            this.categoryName = categoryName;
        }

        public long getRequestCount() {
            return requestCount;
        }

        public void setRequestCount(long requestCount) {
            this.requestCount = requestCount;
        }
    }

    public static class ActivityItem {
        private String type;
        private String title;
        private String detail;
        private String status;
        private LocalDateTime timestamp;

        public ActivityItem() {
        }

        public ActivityItem(String type, String title, String detail, String status, LocalDateTime timestamp) {
            this.type = type;
            this.title = title;
            this.detail = detail;
            this.status = status;
            this.timestamp = timestamp;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getDetail() {
            return detail;
        }

        public void setDetail(String detail) {
            this.detail = detail;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public LocalDateTime getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
        }
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public void setTotalCustomers(long totalCustomers) {
        this.totalCustomers = totalCustomers;
    }

    public long getTotalServiceProviders() {
        return totalServiceProviders;
    }

    public void setTotalServiceProviders(long totalServiceProviders) {
        this.totalServiceProviders = totalServiceProviders;
    }

    public long getTotalSellers() {
        return totalSellers;
    }

    public void setTotalSellers(long totalSellers) {
        this.totalSellers = totalSellers;
    }

    public long getTotalAdmins() {
        return totalAdmins;
    }

    public void setTotalAdmins(long totalAdmins) {
        this.totalAdmins = totalAdmins;
    }

    public long getTotalOwners() {
        return totalOwners;
    }

    public void setTotalOwners(long totalOwners) {
        this.totalOwners = totalOwners;
    }

    public long getTotalListings() {
        return totalListings;
    }

    public void setTotalListings(long totalListings) {
        this.totalListings = totalListings;
    }

    public long getActiveUsers() {
        return activeUsers;
    }

    public void setActiveUsers(long activeUsers) {
        this.activeUsers = activeUsers;
    }

    public long getInactiveUsers() {
        return inactiveUsers;
    }

    public void setInactiveUsers(long inactiveUsers) {
        this.inactiveUsers = inactiveUsers;
    }

    public long getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(long totalRequests) {
        this.totalRequests = totalRequests;
    }

    public long getOpenRequests() {
        return openRequests;
    }

    public void setOpenRequests(long openRequests) {
        this.openRequests = openRequests;
    }

    public long getBookedRequests() {
        return bookedRequests;
    }

    public void setBookedRequests(long bookedRequests) {
        this.bookedRequests = bookedRequests;
    }

    public long getTotalBookings() {
        return totalBookings;
    }

    public void setTotalBookings(long totalBookings) {
        this.totalBookings = totalBookings;
    }

    public long getPendingBookings() {
        return pendingBookings;
    }

    public void setPendingBookings(long pendingBookings) {
        this.pendingBookings = pendingBookings;
    }

    public long getAcceptedBookings() {
        return acceptedBookings;
    }

    public void setAcceptedBookings(long acceptedBookings) {
        this.acceptedBookings = acceptedBookings;
    }

    public long getConfirmedBookings() {
        return confirmedBookings;
    }

    public void setConfirmedBookings(long confirmedBookings) {
        this.confirmedBookings = confirmedBookings;
    }

    public long getInProgressBookings() {
        return inProgressBookings;
    }

    public void setInProgressBookings(long inProgressBookings) {
        this.inProgressBookings = inProgressBookings;
    }

    public long getActiveBookings() {
        return activeBookings;
    }

    public void setActiveBookings(long activeBookings) {
        this.activeBookings = activeBookings;
    }

    public long getCompletedBookings() {
        return completedBookings;
    }

    public void setCompletedBookings(long completedBookings) {
        this.completedBookings = completedBookings;
    }

    public long getCancelledBookings() {
        return cancelledBookings;
    }

    public void setCancelledBookings(long cancelledBookings) {
        this.cancelledBookings = cancelledBookings;
    }

    public BigDecimal getCompletedBookingVolume() {
        return completedBookingVolume;
    }

    public void setCompletedBookingVolume(BigDecimal completedBookingVolume) {
        this.completedBookingVolume = completedBookingVolume;
    }

    public long getTotalQuotations() {
        return totalQuotations;
    }

    public void setTotalQuotations(long totalQuotations) {
        this.totalQuotations = totalQuotations;
    }

    public long getTotalComplaints() {
        return totalComplaints;
    }

    public void setTotalComplaints(long totalComplaints) {
        this.totalComplaints = totalComplaints;
    }

    public long getOpenComplaints() {
        return openComplaints;
    }

    public void setOpenComplaints(long openComplaints) {
        this.openComplaints = openComplaints;
    }

    public List<CategoryStat> getPopularCategories() {
        return popularCategories;
    }

    public void setPopularCategories(List<CategoryStat> popularCategories) {
        this.popularCategories = popularCategories;
    }

    public List<ActivityItem> getRecentActivity() {
        return recentActivity;
    }

    public void setRecentActivity(List<ActivityItem> recentActivity) {
        this.recentActivity = recentActivity;
    }
}

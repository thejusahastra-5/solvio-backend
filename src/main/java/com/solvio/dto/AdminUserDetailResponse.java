package com.solvio.dto;

import java.time.LocalDateTime;
import java.util.List;

public class AdminUserDetailResponse {

    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String role;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private String authProvider;
    private Boolean isActive;
    private LocalDateTime createdAt;

    private QuotationResponse.ProviderSummary providerProfile;
    private List<ServiceRequestResponse> requests;
    private List<QuotationResponse> quotations;
    private List<BookingResponse> bookings;
    private List<ReviewResponse> reviews;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    public String getAuthProvider() {
        return authProvider;
    }

    public void setAuthProvider(String authProvider) {
        this.authProvider = authProvider;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public QuotationResponse.ProviderSummary getProviderProfile() {
        return providerProfile;
    }

    public void setProviderProfile(QuotationResponse.ProviderSummary providerProfile) {
        this.providerProfile = providerProfile;
    }

    public List<ServiceRequestResponse> getRequests() {
        return requests;
    }

    public void setRequests(List<ServiceRequestResponse> requests) {
        this.requests = requests;
    }

    public List<QuotationResponse> getQuotations() {
        return quotations;
    }

    public void setQuotations(List<QuotationResponse> quotations) {
        this.quotations = quotations;
    }

    public List<BookingResponse> getBookings() {
        return bookings;
    }

    public void setBookings(List<BookingResponse> bookings) {
        this.bookings = bookings;
    }

    public List<ReviewResponse> getReviews() {
        return reviews;
    }

    public void setReviews(List<ReviewResponse> reviews) {
        this.reviews = reviews;
    }
}

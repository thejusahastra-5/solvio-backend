
package com.solvio.dto;

import java.time.LocalDateTime;

public class AdminUserResponse {

    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String role;
    private String city;
    private Boolean isActive;
    private LocalDateTime createdAt;

    public AdminUserResponse() {
    }

    public AdminUserResponse(
            Long userId,
            String fullName,
            String email,
            String phone,
            String role,
            String city,
            Boolean isActive,
            LocalDateTime createdAt) {

        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.city = city;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }

    public Long getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getRole() {
        return role;
    }

    public String getCity() {
        return city;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}

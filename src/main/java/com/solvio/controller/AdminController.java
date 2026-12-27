package com.solvio.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.solvio.dto.AdminAnalyticsResponse;
import com.solvio.dto.AdminDashboardResponse;
import com.solvio.dto.AdminUserDetailResponse;
import com.solvio.dto.AdminUserResponse;
import com.solvio.dto.BookingResponse;
import com.solvio.dto.PagedResponse;
import com.solvio.dto.UpdateUserRoleRequest;
import com.solvio.dto.UpdateUserStatusRequest;
import com.solvio.entity.AdminAuditLog;
import com.solvio.service.AdminAuditService;
import com.solvio.service.AdminService;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final AdminAuditService auditService;

    public AdminController(AdminService adminService, AdminAuditService auditService) {
        this.adminService = adminService;
        this.auditService = auditService;
    }

    // Admin Dashboard Statistics (preserved)
    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardResponse> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboardStatistics());
    }

    // Rich Admin Analytics & Recent Activity
    @GetMapping("/analytics")
    public ResponseEntity<AdminAnalyticsResponse> getAnalytics() {
        return ResponseEntity.ok(adminService.getAnalytics());
    }

    // Get all users (preserved list endpoint)
    @GetMapping("/users")
    public ResponseEntity<List<AdminUserResponse>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    // Paginated + Filtered User Management
    @GetMapping("/users/paged")
    public ResponseEntity<PagedResponse<AdminUserResponse>> getUsersPaged(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(adminService.getUsersPaged(role, status, search, page, size));
    }

    // Search users by name
    @GetMapping("/users/search/name")
    public ResponseEntity<List<AdminUserResponse>> searchByName(@RequestParam String name) {
        return ResponseEntity.ok(adminService.searchUsersByName(name));
    }

    // Search users by email
    @GetMapping("/users/search/email")
    public ResponseEntity<List<AdminUserResponse>> searchByEmail(@RequestParam String email) {
        return ResponseEntity.ok(adminService.searchUsersByEmail(email));
    }

    // Get user by ID
    @GetMapping("/users/{userId}")
    public ResponseEntity<AdminUserResponse> getUserById(@PathVariable Long userId) {
        return ResponseEntity.ok(adminService.getUserById(userId));
    }

    // Get comprehensive user details (customer requests/bookings/reviews OR provider profile/quotes/bookings/reviews)
    @GetMapping("/users/{userId}/details")
    public ResponseEntity<AdminUserDetailResponse> getUserDetails(@PathVariable Long userId) {
        return ResponseEntity.ok(adminService.getUserDetails(userId));
    }

    // Activate or deactivate user
    @PutMapping("/users/{userId}/status")
    public ResponseEntity<AdminUserResponse> updateUserStatus(
            @PathVariable Long userId,
            @RequestBody UpdateUserStatusRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                adminService.updateUserStatus(
                        userId,
                        request.getIsActive(),
                        authentication.getName()));
    }

    // Update user role
    @PutMapping("/users/{userId}/role")
    public ResponseEntity<AdminUserResponse> updateUserRole(
            @PathVariable Long userId,
            @RequestBody UpdateUserRoleRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                adminService.updateUserRole(
                        userId,
                        request.getRole(),
                        authentication.getName()));
    }

    // All bookings across platform
    @GetMapping("/bookings")
    public ResponseEntity<List<BookingResponse>> getAllBookings() {
        return ResponseEntity.ok(adminService.getAllBookings());
    }

    // Admin Audit Trail
    @GetMapping("/audit-logs")
    public ResponseEntity<List<AdminAuditLog>> getAuditLogs() {
        return ResponseEntity.ok(auditService.getRecentLogs());
    }
}

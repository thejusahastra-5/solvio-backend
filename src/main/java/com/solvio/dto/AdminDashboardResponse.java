
package com.solvio.dto;

public class AdminDashboardResponse {

    private long totalUsers;
    private long totalCustomers;
    private long totalServiceProviders;
    private long totalSellers;
    private long totalAdmins;
    private long activeUsers;
    private long inactiveUsers;

    public AdminDashboardResponse(
            long totalUsers,
            long totalCustomers,
            long totalServiceProviders,
            long totalSellers,
            long totalAdmins,
            long activeUsers,
            long inactiveUsers) {

        this.totalUsers = totalUsers;
        this.totalCustomers = totalCustomers;
        this.totalServiceProviders = totalServiceProviders;
        this.totalSellers = totalSellers;
        this.totalAdmins = totalAdmins;
        this.activeUsers = activeUsers;
        this.inactiveUsers = inactiveUsers;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public long getTotalServiceProviders() {
        return totalServiceProviders;
    }

    public long getTotalSellers() {
        return totalSellers;
    }

    public long getTotalAdmins() {
        return totalAdmins;
    }

    public long getActiveUsers() {
        return activeUsers;
    }

    public long getInactiveUsers() {
        return inactiveUsers;
    }
}

package com.solvio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class BookingStatusUpdateRequest {

    @NotBlank(message = "Booking status is required")
    private String status;

    @Size(max = 500, message = "Reason cannot exceed 500 characters")
    private String reason;

    public BookingStatusUpdateRequest() {
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

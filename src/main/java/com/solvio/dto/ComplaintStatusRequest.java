
package com.solvio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ComplaintStatusRequest {

    @NotBlank(message = "Complaint status is required")
    private String status;

    @Size(
        max = 500,
        message = "Resolution cannot exceed 500 characters"
    )
    private String resolution;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getResolution() {
        return resolution;
    }

    public void setResolution(String resolution) {
        this.resolution = resolution;
    }
}

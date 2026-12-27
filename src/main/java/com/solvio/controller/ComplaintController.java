package com.solvio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.solvio.dto.ComplaintRequest;
import com.solvio.dto.ComplaintResponse;
import com.solvio.dto.ComplaintStatusRequest;
import com.solvio.service.ComplaintService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @PostMapping("/booking/{bookingId}")
    public ResponseEntity<ComplaintResponse> createComplaint(
            @PathVariable Long bookingId,
            @Valid @RequestBody ComplaintRequest request,
            Authentication authentication) {

        ComplaintResponse complaint = complaintService.createComplaint(
                bookingId,
                request.getDescription(),
                authentication.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(complaint);
    }

    @GetMapping("/my")
    public ResponseEntity<List<ComplaintResponse>> getCustomerComplaints(
            Authentication authentication) {

        return ResponseEntity.ok(
                complaintService.getCustomerComplaints(authentication.getName())
        );
    }

    @GetMapping("/provider/my")
    public ResponseEntity<List<ComplaintResponse>> getProviderComplaints(
            Authentication authentication) {

        return ResponseEntity.ok(
                complaintService.getProviderComplaints(authentication.getName())
        );
    }

    @GetMapping("/admin/all")
    public ResponseEntity<List<ComplaintResponse>> getAllComplaints() {
        return ResponseEntity.ok(complaintService.getAllComplaints());
    }

    @GetMapping("/admin/status/{status}")
    public ResponseEntity<List<ComplaintResponse>> getComplaintsByStatus(
            @PathVariable String status) {

        return ResponseEntity.ok(complaintService.getComplaintsByStatus(status));
    }

    @PutMapping("/admin/{complaintId}/status")
    public ResponseEntity<ComplaintResponse> updateComplaintStatus(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintStatusRequest request,
            Authentication authentication) {

        ComplaintResponse updatedComplaint = complaintService.updateComplaintStatus(
                complaintId,
                request.getStatus(),
                request.getResolution(),
                authentication != null ? authentication.getName() : "ADMIN"
        );

        return ResponseEntity.ok(updatedComplaint);
    }
}

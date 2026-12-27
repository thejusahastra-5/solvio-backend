
package com.solvio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.solvio.entity.Complaint;

@Repository
public interface ComplaintRepository
        extends JpaRepository<Complaint, Long> {

    // Get all complaints submitted by a customer
    List<Complaint> findByCustomer_UserId(Long customerId);

    // Get all complaints related to a provider
    List<Complaint> findByProvider_UserId(Long providerId);

    // Get complaint by ID and customer ID
    Optional<Complaint> findByComplaintIdAndCustomer_UserId(
            Long complaintId,
            Long customerId);

    // Get all complaints by status
    List<Complaint> findByStatus(String status);
}

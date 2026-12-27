package com.solvio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.solvio.entity.Quotation;

@Repository
public interface QuotationRepository extends JpaRepository<Quotation, Long> {

    List<Quotation> findByServiceRequest_RequestId(Long requestId);

    List<Quotation> findByServiceRequest_RequestIdOrderByCreatedAtDesc(Long requestId);

    List<Quotation> findByServiceRequest_Customer_UserIdOrderByCreatedAtDesc(Long customerId);

    List<Quotation> findByProvider_UserId(Long providerId);

    List<Quotation> findByProvider_UserIdOrderByCreatedAtDesc(Long providerId);

    List<Quotation> findByServiceRequest_RequestIdAndProvider_UserId(
            Long requestId, Long providerId);

    List<Quotation> findByStatus(String status);

    long countByServiceRequest_RequestId(Long requestId);
}

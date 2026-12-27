package com.solvio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.solvio.entity.ServiceRequest;

@Repository
public interface ServiceRequestRepository
        extends JpaRepository<ServiceRequest, Long> {

    List<ServiceRequest> findByCustomerUserId(Long customerId);

    List<ServiceRequest> findByCustomerUserIdOrderByCreatedAtDesc(Long customerId);

    List<ServiceRequest> findByStatus(String status);

    List<ServiceRequest> findByStatusOrderByCreatedAtDesc(String status);

    List<ServiceRequest> findAllByOrderByCreatedAtDesc();

    List<ServiceRequest> findByCategoryCategoryId(Long categoryId);

    boolean existsByCategoryCategoryId(Long categoryId);

    long countByStatus(String status);

    long countByCategoryCategoryId(Long categoryId);

    List<ServiceRequest> findByCityIgnoreCase(String city);
}

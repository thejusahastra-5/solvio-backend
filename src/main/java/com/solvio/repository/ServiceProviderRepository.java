
package com.solvio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.solvio.entity.ServiceProvider;

@Repository
public interface ServiceProviderRepository
        extends JpaRepository<ServiceProvider, Long> {

    boolean existsByUserUserId(Long userId);

    ServiceProvider findByUserUserId(Long userId);
}


package com.solvio.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.solvio.entity.Listing;

@Repository
public interface ListingRepository extends JpaRepository<Listing, Long> {

    List<Listing> findByIsActiveTrue();

    List<Listing> findByTitleContainingIgnoreCaseAndIsActiveTrue(
            String title
    );

    List<Listing> findByCategory_CategoryIdAndIsActiveTrue(
            Long categoryId
    );

    boolean existsByCategory_CategoryId(Long categoryId);

    List<Listing> findByLocationContainingIgnoreCaseAndIsActiveTrue(
            String location
    );

    List<Listing> findByPriceBetweenAndIsActiveTrue(
            BigDecimal minPrice,
            BigDecimal maxPrice
    );

    List<Listing> findByUser_EmailIgnoreCase(String email);
}

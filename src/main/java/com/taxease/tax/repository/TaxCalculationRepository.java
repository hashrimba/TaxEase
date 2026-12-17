package com.taxease.tax.repository;

import com.taxease.tax.entity.TaxCalculation;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TaxCalculationRepository extends JpaRepository<TaxCalculation, Long> {
    @EntityGraph(attributePaths = "slabs")
    List<TaxCalculation> findByOwnerIdOrderByCalculatedAtDesc(Long ownerId);
}

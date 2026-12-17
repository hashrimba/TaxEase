package com.taxease.invoice.repository;

import com.taxease.invoice.entity.InvoiceCounter;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface InvoiceCounterRepository extends JpaRepository<InvoiceCounter, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InvoiceCounter> findByOwnerIdAndFinancialYear(@Param("ownerId") Long ownerId,
            @Param("financialYear") String financialYear);
}

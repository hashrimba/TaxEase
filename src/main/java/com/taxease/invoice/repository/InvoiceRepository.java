package com.taxease.invoice.repository;

import com.taxease.invoice.entity.Invoice;
import com.taxease.invoice.entity.InvoiceStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {
    Optional<Invoice> findByIdAndOwnerId(Long id, Long ownerId);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Invoice> findForUpdateByIdAndOwnerId(Long id, Long ownerId);

    @Query("""
            select count(i), coalesce(sum(i.subTotal), 0), coalesce(sum(i.totalCgst), 0),
                   coalesce(sum(i.totalSgst), 0), coalesce(sum(i.totalIgst), 0)
            from Invoice i
            where i.ownerId = :ownerId and i.invoiceDate between :from and :to and i.status in :statuses
            """)
    java.util.List<Object[]> monthTotals(@Param("ownerId") Long ownerId, @Param("from") LocalDate from,
            @Param("to") LocalDate to, @Param("statuses") Collection<InvoiceStatus> statuses);
}

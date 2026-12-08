package com.invoicedesk.repository;

import com.invoicedesk.entity.Invoice;
import com.invoicedesk.entity.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByIdAndUserId(Long id, Long userId);

    List<Invoice> findByUserIdOrderByIssueDateDescIdDesc(Long userId);

    boolean existsByClientId(Long clientId);

    long countByClientId(Long clientId);

    Optional<Invoice> findTopByUserIdAndInvoiceNumberStartingWithOrderByInvoiceNumberDesc(
            Long userId, String prefix);

    List<Invoice> findByStatusAndDueDateBefore(InvoiceStatus status, LocalDate date);

    List<Invoice> findByUserIdAndStatusAndDueDateBefore(Long userId, InvoiceStatus status, LocalDate date);

    List<Invoice> findByRemindersEnabledTrueAndStatusIn(List<InvoiceStatus> statuses);

    @Query("""
        SELECT i FROM Invoice i
        JOIN FETCH i.client c
        WHERE i.user.id = :userId
          AND (:clientId IS NULL OR c.id = :clientId)
          AND (:status IS NULL OR i.status = :status)
          AND (:fromDate IS NULL OR i.issueDate >= :fromDate)
          AND (:toDate IS NULL OR i.issueDate <= :toDate)
          AND (:search IS NULL OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY i.issueDate DESC, i.id DESC
    """)
    List<Invoice> searchInvoices(
            @Param("userId") Long userId,
            @Param("clientId") Long clientId,
            @Param("status") InvoiceStatus status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("search") String search
    );
}

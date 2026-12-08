package com.invoicedesk.repository;

import com.invoicedesk.entity.ReminderLog;
import com.invoicedesk.entity.ReminderType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReminderLogRepository extends JpaRepository<ReminderLog, Long> {

    boolean existsByInvoiceIdAndReminderType(Long invoiceId, ReminderType reminderType);

    List<ReminderLog> findByInvoiceIdOrderBySentAtDesc(Long invoiceId);
}

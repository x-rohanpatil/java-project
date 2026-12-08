package com.invoicedesk.controller;

import com.invoicedesk.dto.ReminderLogResponse;
import com.invoicedesk.security.SecurityUtils;
import com.invoicedesk.service.ReminderService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping("/invoice/{invoiceId}")
    public ResponseEntity<List<ReminderLogResponse>> getInvoiceReminderLogs(@PathVariable Long invoiceId) {
        return ResponseEntity.ok(
                reminderService.getReminderLogsForInvoice(SecurityUtils.getCurrentUserId(), invoiceId));
    }

    /**
     * Manual trigger endpoint so the reminder job can be tested immediately in demos or viva.
     */
    @PostMapping("/run")
    public ResponseEntity<ReminderService.ReminderRunSummary> triggerReminderRun(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate runDate) {
        LocalDate effectiveDate = runDate != null ? runDate : LocalDate.now();
        return ResponseEntity.ok(reminderService.processDailyReminders(effectiveDate));
    }
}

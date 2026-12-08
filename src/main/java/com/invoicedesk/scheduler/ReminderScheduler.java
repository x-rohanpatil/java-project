package com.invoicedesk.scheduler;

import com.invoicedesk.service.ReminderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Runs once per day to mark expired pending invoices as OVERDUE and dispatch payment reminders.
 */
@Component
public class ReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);

    private final ReminderService reminderService;

    public ReminderScheduler(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(cron = "${app.reminder.cron}")
    public void runDailyReminderJob() {
        log.info("Starting scheduled daily invoice reminder job");
        reminderService.processDailyReminders(LocalDate.now());
    }
}

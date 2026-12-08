package com.invoicedesk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main entry point for the InvoiceDesk application.
 * Enables Spring's scheduled task execution for daily payment reminders.
 */
@SpringBootApplication
@EnableScheduling
public class InvoiceDeskApplication {

    public static void main(String[] args) {
        SpringApplication.run(InvoiceDeskApplication.class, args);
    }
}

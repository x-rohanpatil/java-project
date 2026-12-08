package com.invoicedesk.entity;

/**
 * Milestones for automated payment reminder emails.
 * Ensures each milestone is sent at most once per invoice.
 */
public enum ReminderType {
    BEFORE_DUE,  // 3 days before due date
    ON_DUE,      // On the due date
    OVERDUE_1,   // 3 days after due date
    OVERDUE_2,   // 6 days after due date
    OVERDUE_3    // 9 days after due date (maximum 3 overdue reminders)
}

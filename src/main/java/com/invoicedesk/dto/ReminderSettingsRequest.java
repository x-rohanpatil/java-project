package com.invoicedesk.dto;

import jakarta.validation.constraints.Size;

public class ReminderSettingsRequest {

    private boolean remindersEnabled;

    @Size(max = 4000)
    private String reminderTemplate;

    public boolean isRemindersEnabled() {
        return remindersEnabled;
    }

    public void setRemindersEnabled(boolean remindersEnabled) {
        this.remindersEnabled = remindersEnabled;
    }

    public String getReminderTemplate() {
        return reminderTemplate;
    }

    public void setReminderTemplate(String reminderTemplate) {
        this.reminderTemplate = reminderTemplate;
    }
}

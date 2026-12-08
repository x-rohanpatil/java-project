package com.invoicedesk.dto;

public class EmailSendResponse {

    private boolean sent;
    private String recipientEmail;
    private String message;

    public EmailSendResponse(boolean sent, String recipientEmail, String message) {
        this.sent = sent;
        this.recipientEmail = recipientEmail;
        this.message = message;
    }

    public boolean isSent() {
        return sent;
    }

    public void setSent(boolean sent) {
        this.sent = sent;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public void setRecipientEmail(String recipientEmail) {
        this.recipientEmail = recipientEmail;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}

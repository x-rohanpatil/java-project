package com.invoicedesk.dto;

import jakarta.validation.constraints.Size;

public class EmailInvoiceRequest {

    @Size(max = 2000)
    private String message;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}

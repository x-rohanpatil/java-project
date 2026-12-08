package com.invoicedesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ProfileUpdateRequest {

    @NotBlank(message = "Full name is required")
    @Size(max = 120)
    private String fullName;

    @NotBlank(message = "Business name is required")
    @Size(max = 150)
    private String businessName;

    @Size(max = 500)
    private String address;

    @Pattern(
        regexp = "^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$",
        message = "GSTIN must be a valid 15-character code (e.g. 27AADCS1234F1Z5)"
    )
    private String gstin;

    @NotBlank(message = "State is required")
    @Size(max = 80)
    private String state;

    @Size(max = 120)
    private String bankName;

    @Size(max = 60)
    private String accountNumber;

    @Size(max = 20)
    private String ifscCode;

    @Size(max = 100)
    private String upiId;

    @Size(max = 1500000, message = "Logo image is too large (max ~1MB)")
    private String logoBase64;

    @Size(max = 4000)
    private String defaultReminderTemplate;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getGstin() {
        return gstin;
    }

    public void setGstin(String gstin) {
        this.gstin = gstin;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getIfscCode() {
        return ifscCode;
    }

    public void setIfscCode(String ifscCode) {
        this.ifscCode = ifscCode;
    }

    public String getUpiId() {
        return upiId;
    }

    public void setUpiId(String upiId) {
        this.upiId = upiId;
    }

    public String getLogoBase64() {
        return logoBase64;
    }

    public void setLogoBase64(String logoBase64) {
        this.logoBase64 = logoBase64;
    }

    public String getDefaultReminderTemplate() {
        return defaultReminderTemplate;
    }

    public void setDefaultReminderTemplate(String defaultReminderTemplate) {
        this.defaultReminderTemplate = defaultReminderTemplate;
    }
}

package com.invoicedesk.controller;

import com.invoicedesk.dto.ProfileResponse;
import com.invoicedesk.dto.ProfileUpdateRequest;
import com.invoicedesk.security.SecurityUtils;
import com.invoicedesk.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile() {
        return ResponseEntity.ok(profileService.getProfile(SecurityUtils.getCurrentUserId()));
    }

    @PutMapping
    public ResponseEntity<ProfileResponse> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return ResponseEntity.ok(profileService.updateProfile(SecurityUtils.getCurrentUserId(), request));
    }
}

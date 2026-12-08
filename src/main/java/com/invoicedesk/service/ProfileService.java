package com.invoicedesk.service;

import com.invoicedesk.dto.ProfileResponse;
import com.invoicedesk.dto.ProfileUpdateRequest;
import com.invoicedesk.entity.User;
import com.invoicedesk.exception.ResourceNotFoundException;
import com.invoicedesk.repository.UserRepository;
import com.invoicedesk.util.ReminderTemplateUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the freelancer's business profile, payment details, logo, and default reminder template.
 */
@Service
public class ProfileService {

    private final UserRepository userRepository;

    public ProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public User getUserEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        return toProfileResponse(getUserEntity(userId));
    }

    @Transactional
    public ProfileResponse updateProfile(Long userId, ProfileUpdateRequest request) {
        User user = getUserEntity(userId);
        user.setFullName(request.getFullName().trim());
        user.setBusinessName(request.getBusinessName().trim());
        user.setAddress(trimOrNull(request.getAddress()));
        user.setGstin(normalizeUpperOrNull(request.getGstin()));
        user.setState(request.getState().trim());
        user.setBankName(trimOrNull(request.getBankName()));
        user.setAccountNumber(trimOrNull(request.getAccountNumber()));
        user.setIfscCode(normalizeUpperOrNull(request.getIfscCode()));
        user.setUpiId(trimOrNull(request.getUpiId()));

        if (request.getLogoBase64() != null) {
            user.setLogoBase64(request.getLogoBase64().isBlank() ? null : request.getLogoBase64().trim());
        }
        if (request.getDefaultReminderTemplate() != null && !request.getDefaultReminderTemplate().isBlank()) {
            user.setDefaultReminderTemplate(request.getDefaultReminderTemplate());
        } else if (user.getDefaultReminderTemplate() == null) {
            user.setDefaultReminderTemplate(ReminderTemplateUtil.DEFAULT_TEMPLATE);
        }

        User saved = userRepository.save(user);
        return toProfileResponse(saved);
    }

    public ProfileResponse toProfileResponse(User user) {
        ProfileResponse dto = new ProfileResponse();
        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());
        dto.setBusinessName(user.getBusinessName());
        dto.setAddress(user.getAddress());
        dto.setGstin(user.getGstin());
        dto.setState(user.getState());
        dto.setBankName(user.getBankName());
        dto.setAccountNumber(user.getAccountNumber());
        dto.setIfscCode(user.getIfscCode());
        dto.setUpiId(user.getUpiId());
        dto.setLogoBase64(user.getLogoBase64());
        dto.setDefaultReminderTemplate(
                user.getDefaultReminderTemplate() != null
                        ? user.getDefaultReminderTemplate()
                        : ReminderTemplateUtil.DEFAULT_TEMPLATE);
        return dto;
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeUpperOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase();
    }
}

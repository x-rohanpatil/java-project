package com.invoicedesk.service;

import com.invoicedesk.dto.AuthResponse;
import com.invoicedesk.dto.LoginRequest;
import com.invoicedesk.dto.RegisterRequest;
import com.invoicedesk.entity.User;
import com.invoicedesk.exception.ConflictException;
import com.invoicedesk.repository.UserRepository;
import com.invoicedesk.security.CustomUserDetails;
import com.invoicedesk.security.JwtService;
import com.invoicedesk.util.ReminderTemplateUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles user registration and credential authentication, returning signed JWT tokens.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final ProfileService profileService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            ProfileService profileService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.profileService = profileService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().toLowerCase().trim();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setBusinessName(request.getBusinessName().trim());
        user.setState(request.getState().trim());
        user.setAddress(trimOrNull(request.getAddress()));
        user.setGstin(normalizeUpperOrNull(request.getGstin()));
        user.setBankName(trimOrNull(request.getBankName()));
        user.setAccountNumber(trimOrNull(request.getAccountNumber()));
        user.setIfscCode(normalizeUpperOrNull(request.getIfscCode()));
        user.setUpiId(trimOrNull(request.getUpiId()));
        user.setDefaultReminderTemplate(ReminderTemplateUtil.DEFAULT_TEMPLATE);

        User saved = userRepository.save(user);
        CustomUserDetails details = new CustomUserDetails(saved);
        String token = jwtService.generateToken(details);
        return new AuthResponse(token, profileService.toProfileResponse(saved));
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().toLowerCase().trim();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword()));
        CustomUserDetails details = (CustomUserDetails) authentication.getPrincipal();
        User user = profileService.getUserEntity(details.getUserId());
        String token = jwtService.generateToken(details);
        return new AuthResponse(token, profileService.toProfileResponse(user));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String normalizeUpperOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim().toUpperCase();
    }
}

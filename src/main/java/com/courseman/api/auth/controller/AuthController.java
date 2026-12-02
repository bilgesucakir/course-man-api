package com.courseman.api.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.courseman.api.auth.dto.AuthResponse;
import com.courseman.api.auth.dto.LoginRequest;
import com.courseman.api.auth.dto.LogoutRequest;
import com.courseman.api.auth.dto.MessageResponse;
import com.courseman.api.auth.dto.PasswordResetConfirmRequest;
import com.courseman.api.auth.dto.PasswordResetRequest;
import com.courseman.api.auth.dto.RefreshRequest;
import com.courseman.api.auth.dto.RegisterRequest;
import com.courseman.api.auth.service.AuthService;
import com.courseman.api.auth.service.PasswordResetService;
import com.courseman.api.common.web.ClientIp;
import com.courseman.api.security.AccountPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Public auth endpoints (and logout). Bodies are JSON only. */
@Tag(name = "Auth", description = "Sign-up, login, tokens and password reset (public except logout)")
@RestController
@RequestMapping(path = "/api/v1/auth", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    /** 202 whether the email is new or already registered. Log in afterwards; an unverified account may log in. */
    @Operation(summary = "Register an account (answers 202, sends a verification code)")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        authService.register(request, ClientIp.of(http));
        return new MessageResponse("Check your email for a verification code, then log in.");
    }

    @Operation(summary = "Log in with email and password")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return authService.login(request, ClientIp.of(http));
    }

    @Operation(summary = "Exchange a refresh token for new tokens")
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request, HttpServletRequest http) {
        return authService.refresh(request, ClientIp.of(http));
    }

    @Operation(summary = "Log out (revoke the refresh token)")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal AccountPrincipal principal, @Valid @RequestBody LogoutRequest request) {
        authService.logout(principal.accountId(), request.refreshToken());
    }

    @Operation(summary = "Request a password-reset code by email")
    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse requestPasswordReset(@Valid @RequestBody PasswordResetRequest request, HttpServletRequest http) {
        passwordResetService.request(request.email(), ClientIp.of(http));
        return new MessageResponse("If the email belongs to an account, a code has been sent.");
    }

    @Operation(summary = "Set a new password with the reset code")
    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequest request, HttpServletRequest http) {
        passwordResetService.confirm(request, ClientIp.of(http));
    }
}

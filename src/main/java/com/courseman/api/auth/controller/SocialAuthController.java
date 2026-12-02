package com.courseman.api.auth.controller;

import com.courseman.api.auth.dto.AppleNotificationRequest;
import com.courseman.api.auth.dto.AppleSignInRequest;
import com.courseman.api.auth.dto.GoogleSignInRequest;
import com.courseman.api.auth.dto.SocialCompleteRequest;
import com.courseman.api.auth.dto.SocialSignInResponse;
import com.courseman.api.auth.service.AppleNotificationService;
import com.courseman.api.auth.service.SocialAuthService;
import com.courseman.api.common.web.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Sign in with Google / Apple and Apple's notifications. All public (SecurityConfig) and rate limited per IP. */
@RestController
@RequestMapping(path = "/api/v1/auth", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
public class SocialAuthController {

    private final SocialAuthService socialAuth;
    private final AppleNotificationService notifications;

    public SocialAuthController(SocialAuthService socialAuth, AppleNotificationService notifications) {
        this.socialAuth = socialAuth;
        this.notifications = notifications;
    }

    @PostMapping("/google")
    public SocialSignInResponse google(@Valid @RequestBody GoogleSignInRequest request, HttpServletRequest http) {
        return socialAuth.signInWithGoogle(request, ClientIp.of(http));
    }

    @PostMapping("/apple")
    public SocialSignInResponse apple(@Valid @RequestBody AppleSignInRequest request, HttpServletRequest http) {
        return socialAuth.signInWithApple(request, ClientIp.of(http));
    }

    @PostMapping("/social/complete")
    public SocialSignInResponse complete(@Valid @RequestBody SocialCompleteRequest request, HttpServletRequest http) {
        return socialAuth.complete(request, ClientIp.of(http));
    }

    /** Called by Apple, not by our apps. 200 for every valid payload. */
    @PostMapping("/apple/notifications")
    public void appleNotification(@Valid @RequestBody AppleNotificationRequest request, HttpServletRequest http) {
        notifications.handle(request.payload(), ClientIp.of(http));
    }
}

package com.courseman.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * An account with an unverified email can log in, but may call only the endpoints on the allow-list (auth, email
 * verification, reading its own account, logout, account deletion). Everything else gets 403 EMAIL_NOT_VERIFIED.
 * Runs right after the token is authenticated, so new endpoints are "verified only" by default.
 */
public class EmailVerifiedFilter extends OncePerRequestFilter {

    private final RequestMatcher allowedWhenUnverified;

    public EmailVerifiedFilter(RequestMatcher allowedWhenUnverified) {
        this.allowedWhenUnverified = allowedWhenUnverified;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AccountPrincipal p && !p.emailVerified()
                && !allowedWhenUnverified.matches(request)) {
            JsonSecurityResponses.write(response, HttpServletResponse.SC_FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Verify your email address first.");
            return;
        }
        chain.doFilter(request, response);
    }
}

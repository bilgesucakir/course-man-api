package com.courseman.api.auth;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.courseman.api.support.AuthTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "courseman.rate-limit.login-per-account=3",
        "courseman.rate-limit.reset-request-per-account=2"})
class RateLimitTest extends AuthTestBase {

    @Test
    void loginIsLimitedPerAccountEvenWithTheRightPassword() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);
        for (int i = 0; i < 3; i++) {
            mvc.perform(postJson("/api/v1/auth/login", json("email", email, "password", "WrongPassword123"))).andExpect(status().isUnauthorized());
        }
        mvc.perform(postJson("/api/v1/auth/login", json("email", email, "password", PASSWORD)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(header().exists("Retry-After"));
        // The limit is per account: another email is not affected.
        String other = uniqueEmail();
        register(other, PASSWORD);
        mvc.perform(postJson("/api/v1/auth/login", json("email", other, "password", PASSWORD))).andExpect(status().isOk());
    }

    @Test
    void passwordResetRequestsAreLimitedAlsoForUnknownEmails() throws Exception {
        String email = uniqueEmail();
        for (int i = 0; i < 2; i++) {
            mvc.perform(postJson("/api/v1/auth/password-reset/request", json("email", email))).andExpect(status().isAccepted());
        }
        mvc.perform(postJson("/api/v1/auth/password-reset/request", json("email", email))).andExpect(status().isTooManyRequests());
    }
}

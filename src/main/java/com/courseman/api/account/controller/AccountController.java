package com.courseman.api.account.controller;

import com.courseman.api.account.dto.AccountResponse;
import com.courseman.api.account.dto.ChangePasswordRequest;
import com.courseman.api.account.dto.DeleteAccountRequest;
import com.courseman.api.account.dto.VerifyCodeRequest;
import com.courseman.api.account.service.AccountDeletionService;
import com.courseman.api.account.service.AccountService;
import com.courseman.api.account.service.EmailVerificationService;
import com.courseman.api.auth.dto.MessageResponse;
import com.courseman.api.common.web.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Account endpoints. No "/me": the id is in the path and every method checks it with {@code @access}.
 * Which of them an unverified account may call is decided in SecurityConfig (the allow-list).
 */
@RestController
@RequestMapping(path = "/api/v1/accounts/{accountId}", produces = MediaType.APPLICATION_JSON_VALUE)
public class AccountController {

    private final AccountService accountService;
    private final EmailVerificationService verificationService;
    private final AccountDeletionService deletionService;

    public AccountController(AccountService accountService, EmailVerificationService verificationService,
                             AccountDeletionService deletionService) {
        this.accountService = accountService;
        this.verificationService = verificationService;
        this.deletionService = deletionService;
    }

    @GetMapping
    @PreAuthorize("@access.isSelfOrAdmin(#accountId)")
    public AccountResponse get(@PathVariable UUID accountId) {
        return accountService.get(accountId);
    }

    @PostMapping(path = "/email-verification/confirm", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("@access.isSelf(#accountId)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmEmail(@PathVariable UUID accountId, @Valid @RequestBody VerifyCodeRequest request, HttpServletRequest http) {
        verificationService.confirm(accountId, request.code(), ClientIp.of(http));
    }

    @PostMapping("/email-verification/resend")
    @PreAuthorize("@access.isSelf(#accountId)")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse resendVerification(@PathVariable UUID accountId, HttpServletRequest http) {
        verificationService.resend(accountId, ClientIp.of(http));
        return new MessageResponse("If the email is not verified yet, a new code has been sent.");
    }

    @PostMapping("/deletion-code")
    @PreAuthorize("@access.isSelf(#accountId)")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse sendDeletionCode(@PathVariable UUID accountId, HttpServletRequest http) {
        verificationService.sendDeletionCode(accountId, deletionService.hasPassword(accountId), ClientIp.of(http));
        return new MessageResponse("A confirmation code has been sent.");
    }

    @DeleteMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("@access.isSelf(#accountId)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID accountId, @Valid @RequestBody(required = false) DeleteAccountRequest request,
                       HttpServletRequest http) {
        deletionService.delete(accountId, request, ClientIp.of(http));
    }

    @PostMapping("/sessions/revoke-all")
    @PreAuthorize("@access.isSelf(#accountId)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeAllSessions(@PathVariable UUID accountId) {
        accountService.revokeAllSessions(accountId);
    }

    @PutMapping(path = "/password", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("@access.isSelf(#accountId)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@PathVariable UUID accountId, @Valid @RequestBody ChangePasswordRequest request, HttpServletRequest http) {
        accountService.changePassword(accountId, request, ClientIp.of(http));
    }
}

package com.courseman.api.entity.account.enums;

public enum OneTimeCodePurpose {
    VERIFY_EMAIL,
    RESET_PASSWORD,
    /** Confirms deleting the account, for accounts that have no password to re-authenticate with. */
    DELETE_ACCOUNT,
    /** Confirms deleting a provider, for owners that have no password to re-authenticate with. */
    DELETE_PROVIDER
}

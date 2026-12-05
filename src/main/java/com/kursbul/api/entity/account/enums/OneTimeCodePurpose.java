package com.kursbul.api.entity.account.enums;

public enum OneTimeCodePurpose {
    VERIFY_EMAIL,
    RESET_PASSWORD,
    /** Confirms deleting the account, for accounts that have no password to re-authenticate with. */
    DELETE_ACCOUNT,
    /** Confirms deleting a provider, for owners that have no password to re-authenticate with. */
    DELETE_PROVIDER,
    /** Proves control of the CURRENT email before it is changed, for accounts without a password (sent to the current address). */
    EMAIL_CHANGE_OLD,
    /** Confirms a new email address (sent to the NEW address; the address is stored with the code). */
    EMAIL_CHANGE_NEW
}

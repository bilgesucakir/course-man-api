package com.kursbul.api.security;

import com.kursbul.api.entity.account.enums.AccountType;
import java.util.UUID;

/** Who is calling, loaded from the database on every request (never from the token). */
public record AccountPrincipal(UUID accountId, AccountType accountType, boolean emailVerified, UUID sessionId) {
}

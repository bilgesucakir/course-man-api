package com.courseman.api.security;

import java.util.Collection;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

/** The authenticated state of one request: the principal and the authorities read from the database. */
public class AccountAuthentication extends AbstractAuthenticationToken {

    private final AccountPrincipal principal;

    public AccountAuthentication(AccountPrincipal principal, Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.principal = principal;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public AccountPrincipal getPrincipal() {
        return principal;
    }

    @Override
    public String getName() {
        return principal.accountId().toString();
    }
}

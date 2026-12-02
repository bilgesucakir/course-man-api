package com.courseman.api.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Signs fake Google / Apple ID tokens with a test RSA key. The tests' verifiers trust only {@link #KEYS}. */
public final class SocialTokens {

    public static final String GOOGLE_CLIENT = "test-google-client";
    public static final String APPLE_CLIENT = "com.example.app";
    public static final KeyPair KEYS = generate();
    /** A different key: tokens signed with it must be rejected. */
    public static final KeyPair OTHER_KEYS = generate();

    private SocialTokens() {
    }

    private static KeyPair generate() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(2048);
            return g.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static RSAPublicKey publicKey() {
        return (RSAPublicKey) KEYS.getPublic();
    }

    public static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static Builder google(String sub, String email) {
        return new Builder("https://accounts.google.com", GOOGLE_CLIENT, sub)
                .claim("email", email).claim("email_verified", true).claim("given_name", "Gül").claim("family_name", "Yılmaz");
    }

    /** An Apple token whose nonce claim matches {@code rawNonce}. */
    public static Builder apple(String sub, String email, String rawNonce) {
        Builder b = new Builder("https://appleid.apple.com", APPLE_CLIENT, sub).claim("nonce", sha256Hex(rawNonce));
        return email == null ? b : b.claim("email", email).claim("is_private_email", "false");
    }

    public static final class Builder {
        private final String iss;
        private String aud;
        private final String sub;
        private Instant iat = Instant.now();
        private Instant exp = Instant.now().plusSeconds(3600);
        private final Map<String, Object> extra = new LinkedHashMap<>();
        private String iss2;

        Builder(String iss, String aud, String sub) {
            this.iss = iss;
            this.aud = aud;
            this.sub = sub;
        }

        public Builder iss(String v) {
            this.iss2 = v;
            return this;
        }

        public Builder aud(String v) {
            this.aud = v;
            return this;
        }

        public Builder iat(Instant v) {
            this.iat = v;
            return this;
        }

        public Builder exp(Instant v) {
            this.exp = v;
            return this;
        }

        public Builder claim(String name, Object value) {
            extra.put(name, value);
            return this;
        }

        public Builder without(String name) {
            extra.remove(name);
            return this;
        }

        public String sign() {
            return sign(KEYS);
        }

        public String sign(KeyPair keys) {
            JWTClaimsSet.Builder c = new JWTClaimsSet.Builder()
                    .issuer(iss2 != null ? iss2 : iss).audience(List.of(aud)).subject(sub)
                    .issueTime(Date.from(iat)).expirationTime(Date.from(exp));
            extra.forEach(c::claim);
            try {
                SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build(), c.build());
                jwt.sign(new RSASSASigner((RSAPrivateKey) keys.getPrivate()));
                return jwt.serialize();
            } catch (JOSEException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}

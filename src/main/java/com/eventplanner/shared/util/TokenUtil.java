package com.eventplanner.shared.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Cryptographic token generation and SHA-256 hashing utilities.
 */
public final class TokenUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private TokenUtil() {
    }

    /**
     * Generates a cryptographically random UUID v4 string for guest RSVP links.
     *
     * @return 36-character UUID string
     */
    public static String generateUuidToken() {
        return UUID.randomUUID().toString();
    }

    /**
     * Generates a URL-safe random token for password reset flows.
     *
     * @return 43-character Base64 URL token
     */
    public static String generateSecureResetToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Computes a lowercase 64-character SHA-256 hex digest of a raw token.
     *
     * @param rawToken plaintext token
     * @return 64-character hex digest
     */
    public static String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", ex);
        }
    }
}

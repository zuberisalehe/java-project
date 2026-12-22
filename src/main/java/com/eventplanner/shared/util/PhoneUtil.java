package com.eventplanner.shared.util;

import com.eventplanner.shared.exception.BusinessValidationException;

import java.util.regex.Pattern;

/**
 * Utility for validating and normalizing Tanzanian mobile phone numbers to E.164 ({@code +255...}).
 */
public final class PhoneUtil {

    public static final String TZ_PHONE_REGEX = "^(\\+255|0)[67]\\d{8}$";
    private static final Pattern TZ_PHONE_PATTERN = Pattern.compile(TZ_PHONE_REGEX);

    private PhoneUtil() {
    }

    /**
     * Checks whether a trimmed phone string matches the Tanzanian mobile format {@code ^(\+255|0)[67]\d{8}$}.
     *
     * @param rawPhone raw phone input
     * @return true if valid
     */
    public static boolean isValid(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return false;
        }
        String sanitized = stripSeparators(rawPhone);
        return TZ_PHONE_PATTERN.matcher(sanitized).matches();
    }

    /**
     * Normalizes a Tanzanian mobile phone number to {@code +255XXXXXXXXX}.
     * Returns {@code null} when input is null or blank.
     *
     * @param rawPhone raw phone string
     * @return normalized E.164 phone string, or {@code null} if blank
     * @throws BusinessValidationException if the phone number is non-blank and invalid
     */
    public static String normalizeNullable(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return null;
        }
        return normalize(rawPhone);
    }

    /**
     * Normalizes a required Tanzanian mobile phone number to {@code +255XXXXXXXXX}.
     *
     * @param rawPhone raw phone string
     * @return normalized E.164 phone string
     * @throws BusinessValidationException if the phone number is blank or does not match {@link #TZ_PHONE_REGEX}
     */
    public static String normalize(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            throw new BusinessValidationException("phone", "Phone number is required");
        }
        String sanitized = stripSeparators(rawPhone);
        if (!TZ_PHONE_PATTERN.matcher(sanitized).matches()) {
            throw new BusinessValidationException(
                    "phone",
                    "Phone must be a valid Tanzanian mobile number (+2556/7XXXXXXXX or 06/07XXXXXXXX)"
            );
        }
        if (sanitized.startsWith("0")) {
            return "+255" + sanitized.substring(1);
        }
        return sanitized;
    }

    private static String stripSeparators(String value) {
        return value.trim().replaceAll("[\\s\\-()]", "");
    }
}

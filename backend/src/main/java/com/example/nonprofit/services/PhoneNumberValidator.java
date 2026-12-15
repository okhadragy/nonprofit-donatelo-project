package com.example.nonprofit.services;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.regex.Pattern;

public final class PhoneNumberValidator {

    private static final Pattern ALLOWED_FORMAT = Pattern.compile("^\\+?[0-9(][0-9\\s\\-().]*$");
    private static final int MIN_DIGITS = 7;
    private static final int MAX_DIGITS = 15;

    private PhoneNumberValidator() {
    }

    /**
     * Normalizes an optional phone number (blank -> null) and validates its format when provided.
     */
    public static String normalizeAndValidate(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return null;
        }
        String trimmed = rawPhone.trim();
        if (!ALLOWED_FORMAT.matcher(trimmed).matches()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Phone number may only contain digits, spaces, dashes, parentheses, and an optional leading +");
        }
        String digitsOnly = trimmed.replaceAll("\\D", "");
        if (digitsOnly.length() < MIN_DIGITS || digitsOnly.length() > MAX_DIGITS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Phone number must contain between 7 and 15 digits");
        }
        return trimmed;
    }
}

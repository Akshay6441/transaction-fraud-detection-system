package com.amex.prep.fraudcheckservice.service;

import java.util.Locale;
import java.util.Set;

/** Simple local checks. They use no outside data provider. */
final class ContactChecks {

    private static final Set<String> DISPOSABLE = Set.of(
            "mailinator.com", "guerrillamail.com", "10minutemail.com", "tempmail.com",
            "temp-mail.org", "yopmail.com", "trashmail.com", "getnada.com", "sharklasers.com",
            "throwawaymail.com", "maildrop.cc", "dispostable.com", "fakeinbox.com");

    private ContactChecks() {
    }

    static String domain(String email) {
        return email == null || !email.contains("@") ? null
                : email.substring(email.lastIndexOf('@') + 1).toLowerCase(Locale.ROOT);
    }

    static boolean disposableEmail(String email) {
        String domain = domain(email);
        return domain != null && DISPOSABLE.contains(domain);
    }

    /** Too short, almost one repeated digit, or a keyboard-style sequence. */
    static boolean suspiciousPhone(String phone) {
        if (phone == null) {
            return false;
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() < 8) {
            return true;
        }
        String last = digits.substring(Math.max(0, digits.length() - 10));
        return last.chars().distinct().count() <= 2
                || "01234567890".contains(last) || "09876543210".contains(last);
    }
}

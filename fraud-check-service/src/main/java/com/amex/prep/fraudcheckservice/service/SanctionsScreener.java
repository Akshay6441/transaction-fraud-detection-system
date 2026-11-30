package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.model.SanctionEntry;
import com.amex.prep.fraudcheckservice.repository.SanctionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Compares names with the screening list, ignoring case, punctuation and word order, and
 * allowing small spelling differences. Real screening also needs aliases, birth dates,
 * other alphabets and maintained official lists.
 */
@Service
@RequiredArgsConstructor
public class SanctionsScreener {

    private final SanctionRepository repository;

    /** Describes the first match at or above the given similarity. */
    public Optional<String> match(String cardHolder, String merchant, double minimum) {
        List<SanctionEntry> entries = repository.findAll();
        for (SanctionEntry entry : entries) {
            if (similarity(cardHolder, entry.getName()) >= minimum) {
                return Optional.of("Cardholder name resembles listed name " + entry.getName());
            }
            if (similarity(merchant, entry.getName()) >= minimum) {
                return Optional.of("Merchant name resembles listed name " + entry.getName());
            }
        }
        return Optional.empty();
    }

    /** From 0 (different) to 1 (same). A name containing every listed word also scores 1. */
    static double similarity(String name, String listed) {
        List<String> given = words(name);
        List<String> wanted = words(listed);
        if (given.isEmpty() || wanted.isEmpty()) {
            return 0;
        }
        if (wanted.size() > 1 && given.containsAll(wanted)) {
            return 1;
        }
        // Sorted words ignore word order; the written order covers a typo that changes the sorting.
        return Math.max(ratio(String.join(" ", given), String.join(" ", wanted)),
                ratio(String.join(" ", split(name)), String.join(" ", split(listed))));
    }

    private static double ratio(String a, String b) {
        return 1 - (double) distance(a, b) / Math.max(a.length(), b.length());
    }

    private static List<String> words(String text) {
        return split(text).stream().sorted().toList();
    }

    private static List<String> split(String text) {
        if (text == null) {
            return List.of();
        }
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{M}\\p{N}]+"))
                .filter(w -> !w.isEmpty()).toList();
    }

    /** Number of single-character edits between two strings (Levenshtein). */
    private static int distance(String a, String b) {
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            row[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int diagonal = row[0];
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int above = row[j];
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                row[j] = Math.min(Math.min(row[j - 1] + 1, above + 1), diagonal + cost);
                diagonal = above;
            }
        }
        return row[b.length()];
    }
}

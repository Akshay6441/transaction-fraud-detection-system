package com.amex.prep.transactionservice.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sessions for people who signed in through single sign-on. They are kept in memory, so a
 * restart signs those users out. Running several API instances would need a shared store.
 */
@Service
public class SessionService {

    private static final Duration TICKET_LIFE = Duration.ofMinutes(1);
    private static final Duration SESSION_LIFE = Duration.ofHours(8);

    public record Session(String username, String token) {
    }

    private record Entry(String username, String verifier, Instant expires) {
    }

    private final Map<String, Entry> tickets = new ConcurrentHashMap<>();
    private final Map<String, Entry> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    /**
     * A short-lived, single-use code handed to the browser after sign-in. It only works
     * together with the verifier that the same browser chose before signing in.
     */
    public String ticket(String username, String verifier) {
        removeExpired(tickets);
        String ticket = newSecret();
        tickets.put(ticket, new Entry(username, verifier, Instant.now().plus(TICKET_LIFE)));
        return ticket;
    }

    public Optional<Session> redeem(String ticket, String verifier) {
        Entry entry = tickets.remove(ticket);
        if (entry == null || entry.expires().isBefore(Instant.now()) || !MessageDigest.isEqual(
                entry.verifier().getBytes(StandardCharsets.UTF_8),
                verifier.getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }
        removeExpired(sessions);
        String token = newSecret();
        sessions.put(token, new Entry(entry.username(), null, Instant.now().plus(SESSION_LIFE)));
        return Optional.of(new Session(entry.username(), token));
    }

    public Optional<String> username(String token) {
        return Optional.ofNullable(sessions.get(token))
                .filter(e -> e.expires().isAfter(Instant.now()))
                .map(Entry::username);
    }

    public void end(String token) {
        sessions.remove(token);
    }

    private String newSecret() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void removeExpired(Map<String, Entry> entries) {
        Instant now = Instant.now();
        entries.values().removeIf(e -> e.expires().isBefore(now));
    }
}

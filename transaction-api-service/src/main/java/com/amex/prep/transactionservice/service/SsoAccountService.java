package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.AppUser;
import com.amex.prep.transactionservice.model.Role;
import com.amex.prep.transactionservice.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Creates and updates the local record of a user who signs in through the identity provider. */
@Service
@RequiredArgsConstructor
public class SsoAccountService {

    /** Stored as the creator. Parentheses are not allowed in usernames, so it cannot clash. */
    static final String MARKER = "(sso)";
    static final String ADMIN_ROLE = "fraud-admin";
    static final String ANALYST_ROLE = "fraud-analyst";

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    /** Returns the username, or refuses the sign-in. */
    @Transactional
    public String signIn(String preferredUsername, List<String> roles) {
        String name = preferredUsername == null ? "" : preferredUsername.toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9._@-]{3,50}")) {
            throw refused("The username from the identity provider cannot be used");
        }
        Role role;
        if (roles != null && roles.contains(ADMIN_ROLE)) {
            role = Role.ADMIN;
        } else if (roles != null && roles.contains(ANALYST_ROLE)) {
            role = Role.ANALYST;
        } else {
            throw refused("The account has no Fraud Desk role");
        }
        AppUser user = repository.findById(name).orElse(null);
        if (user == null) {
            // The random password means this account can only be used through single sign-on.
            user = new AppUser(name, encoder.encode(UUID.randomUUID().toString()), role, true,
                    Instant.now(), MARKER);
        } else if (!MARKER.equals(user.getCreatedBy())) {
            // Never let an outside account take over a local one that has the same name.
            throw refused("A local account already uses this username");
        } else if (!user.isEnabled()) {
            throw refused("This account has been disabled");
        }
        user.setRole(role);
        repository.save(user);
        audit.record(name, "SSO_LOGIN", name, "Role " + role);
        return name;
    }

    private static ApiException refused(String reason) {
        return new ApiException(HttpStatus.FORBIDDEN, reason);
    }
}

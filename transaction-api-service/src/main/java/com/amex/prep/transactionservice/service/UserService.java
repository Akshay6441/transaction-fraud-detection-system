package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.CreateUserRequest;
import com.amex.prep.transactionservice.dto.UpdateUserRequest;
import com.amex.prep.transactionservice.dto.UserResponse;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.AppUser;
import com.amex.prep.transactionservice.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    @Override
    public UserDetails loadUserByUsername(String username) {
        AppUser user = repository.findById(username)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        return User.withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .disabled(!user.isEnabled())
                .build();
    }

    public List<UserResponse> list() {
        return repository.findAll(Sort.by("username")).stream().map(UserResponse::of).toList();
    }

    @Transactional
    public UserResponse create(CreateUserRequest request, String actor) {
        if (repository.existsById(request.getUsername())) {
            throw new ApiException(HttpStatus.CONFLICT, "That username is already taken");
        }
        AppUser user = repository.save(new AppUser(request.getUsername(),
                encoder.encode(request.getPassword()), request.getRole(), true, Instant.now(), actor));
        audit.record(actor, "USER_CREATED", user.getUsername(), "Role " + user.getRole());
        return UserResponse.of(user);
    }

    @Transactional
    public UserResponse update(String username, UpdateUserRequest request, String actor) {
        AppUser user = find(username);
        boolean disables = Boolean.FALSE.equals(request.getEnabled());
        boolean changesRole = request.getRole() != null && request.getRole() != user.getRole();
        // An administrator cannot lock themselves out, so one always remains.
        if (username.equals(actor) && (disables || changesRole)) {
            throw new ApiException(HttpStatus.CONFLICT, "You cannot disable or change your own role");
        }
        if (SsoAccountService.MARKER.equals(user.getCreatedBy())
                && (changesRole || request.getPassword() != null)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Role and password of this account are managed by single sign-on");
        }
        List<String> changes = new ArrayList<>();
        if (request.getEnabled() != null && request.getEnabled() != user.isEnabled()) {
            user.setEnabled(request.getEnabled());
            changes.add(request.getEnabled() ? "enabled" : "disabled");
        }
        if (changesRole) {
            user.setRole(request.getRole());
            changes.add("role " + request.getRole());
        }
        if (request.getPassword() != null) {
            user.setPasswordHash(encoder.encode(request.getPassword()));
            changes.add("password reset");
        }
        repository.save(user);
        if (!changes.isEmpty()) {
            audit.record(actor, "USER_UPDATED", username, String.join(", ", changes));
        }
        return UserResponse.of(user);
    }

    @Transactional
    public void changeOwnPassword(String username, String currentPassword, String newPassword) {
        AppUser user = find(username);
        // 400 rather than 401: the caller is signed in, only the typed value is wrong.
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The current password is not correct");
        }
        user.setPasswordHash(encoder.encode(newPassword));
        repository.save(user);
        audit.record(username, "PASSWORD_CHANGED", username, null);
    }

    private AppUser find(String username) {
        return repository.findById(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found: " + username));
    }
}

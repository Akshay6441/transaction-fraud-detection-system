package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.CreateUserRequest;
import com.amex.prep.transactionservice.dto.UpdateUserRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.AppUser;
import com.amex.prep.transactionservice.model.Role;
import com.amex.prep.transactionservice.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private final AppUserRepository repository = mock(AppUserRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final UserService service = new UserService(repository, encoder, mock(AuditService.class));

    private AppUser stored(String username, Role role) {
        AppUser user = new AppUser(username, encoder.encode("old-password"), role, true,
                Instant.now(), "system");
        when(repository.findById(username)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void create_storesOnlyAHashOfThePassword() {
        when(repository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("priya");
        request.setPassword("secret-password");
        request.setRole(Role.ANALYST);

        service.create(request, "admin");

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("secret-password");
        assertThat(encoder.matches("secret-password", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void disabledUserCannotSignIn() {
        AppUser user = stored("priya", Role.ANALYST);
        UpdateUserRequest request = new UpdateUserRequest();
        request.setEnabled(false);

        service.update("priya", request, "admin");

        assertThat(user.isEnabled()).isFalse();
        assertThat(service.loadUserByUsername("priya").isEnabled()).isFalse();
    }

    @Test
    void adminCannotDisableThemselves() {
        stored("admin", Role.ADMIN);
        UpdateUserRequest request = new UpdateUserRequest();
        request.setEnabled(false);

        assertThatThrownBy(() -> service.update("admin", request, "admin"))
                .isInstanceOf(ApiException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void passwordChangeNeedsTheCurrentPassword() {
        AppUser user = stored("priya", Role.ANALYST);

        assertThatThrownBy(() -> service.changeOwnPassword("priya", "wrong", "new-password"))
                .isInstanceOf(ApiException.class);
        service.changeOwnPassword("priya", "old-password", "new-password");

        assertThat(encoder.matches("new-password", user.getPasswordHash())).isTrue();
    }
}

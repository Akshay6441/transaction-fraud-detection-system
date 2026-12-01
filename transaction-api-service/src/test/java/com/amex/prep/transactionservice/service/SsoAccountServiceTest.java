package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.AppUser;
import com.amex.prep.transactionservice.model.Role;
import com.amex.prep.transactionservice.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SsoAccountServiceTest {

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final SsoAccountService service =
            new SsoAccountService(users, mock(PasswordEncoder.class), mock(AuditService.class));

    @Test
    void createsAnAccountWithTheProvidersRole() {
        assertThat(service.signIn("Sam", List.of("fraud-analyst"))).isEqualTo("sam");

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ANALYST);
    }

    @Test
    void refusesALocalAccountWithTheSameName() {
        when(users.findById("admin")).thenReturn(Optional.of(
                new AppUser("admin", "hash", Role.ADMIN, true, Instant.now(), "system")));

        assertThatThrownBy(() -> service.signIn("admin", List.of("fraud-admin")))
                .isInstanceOf(ApiException.class);
        verify(users, never()).save(any());
    }

    @Test
    void refusesAccountsWithoutARoleOrDisabledOnes() {
        assertThatThrownBy(() -> service.signIn("sam", List.of("other")))
                .isInstanceOf(ApiException.class);
        when(users.findById("kim")).thenReturn(Optional.of(
                new AppUser("kim", "hash", Role.ANALYST, false, Instant.now(), "(sso)")));
        assertThatThrownBy(() -> service.signIn("kim", List.of("fraud-analyst")))
                .isInstanceOf(ApiException.class);
    }
}

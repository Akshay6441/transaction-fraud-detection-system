package com.amex.prep.transactionservice.config;

import com.amex.prep.transactionservice.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LoginFailureListener {

    private final AuditService audit;

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        String name = String.valueOf(event.getAuthentication().getName());
        audit.record(name, "LOGIN_FAILED", name, event.getException().getClass().getSimpleName());
    }
}

package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.SsoSessionRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.service.SessionService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;

@RestController
public class SsoController {

    /** HTTP session attribute that carries the browser's verifier through the sign-in. */
    public static final String VERIFIER = "sso-verifier";

    private final SessionService sessions;
    private final boolean enabled;

    public SsoController(SessionService sessions, @Value("${app.sso.enabled:false}") boolean enabled) {
        this.sessions = sessions;
        this.enabled = enabled;
    }

    /** Tells the sign-in page whether to offer single sign-on. */
    @GetMapping("/api/v1/auth/sso")
    public Map<String, Boolean> status() {
        return Map.of("enabled", enabled);
    }

    /** The browser opens this address to start signing in. */
    @GetMapping("/sso/start")
    public ResponseEntity<Void> start(@RequestParam("verifier") String verifier, HttpSession session) {
        if (!enabled || !verifier.matches("[A-Za-z0-9_-]{32,100}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Single sign-on cannot be started");
        }
        session.setAttribute(VERIFIER, verifier);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create("/oauth2/authorization/sso")).build();
    }

    @PostMapping("/api/v1/auth/sso/session")
    public SessionService.Session open(@Valid @RequestBody SsoSessionRequest request) {
        return sessions.redeem(request.getTicket(), request.getVerifier())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,
                        "Sign-in expired. Try again"));
    }

    @DeleteMapping("/api/v1/auth/sso/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void close(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        if (authorization.startsWith("Bearer ")) {
            sessions.end(authorization.substring(7));
        }
    }
}

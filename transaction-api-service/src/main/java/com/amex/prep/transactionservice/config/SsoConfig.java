package com.amex.prep.transactionservice.config;

import com.amex.prep.transactionservice.controller.SsoController;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.service.AuditService;
import com.amex.prep.transactionservice.service.SessionService;
import com.amex.prep.transactionservice.service.SsoAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;


/**
 * OpenID Connect sign-in, only when app.sso.enabled is true. Spring Security performs the
 * code exchange and verifies the identity token; the browser then receives a one-time ticket.
 */
@Configuration
@ConditionalOnProperty(name = "app.sso.enabled", havingValue = "true")
@Slf4j
public class SsoConfig {

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(
            @Value("${app.sso.client-id}") String clientId,
            @Value("${app.sso.client-secret}") String clientSecret,
            @Value("${app.sso.authorization-url}") String authorizationUrl,
            @Value("${app.sso.token-url}") String tokenUrl,
            @Value("${app.sso.jwks-url}") String jwksUrl,
            @Value("${app.sso.issuer}") String issuer) {
        if (clientSecret.isBlank()) {
            throw new IllegalStateException("Single sign-on is enabled but SSO_CLIENT_SECRET is empty");
        }
        return new InMemoryClientRegistrationRepository(ClientRegistration.withRegistrationId("sso")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile", "email")
                .authorizationUri(authorizationUrl)
                .tokenUri(tokenUrl)
                .jwkSetUri(jwksUrl)
                .issuerUri(issuer)
                .userNameAttributeName("sub")
                .build());
    }

    @Bean
    @Order(1)
    public SecurityFilterChain ssoFilterChain(HttpSecurity http, ClientRegistrationRepository clients,
                                              SsoAccountService accounts, SessionService sessions,
                                              AuditService audit,
                                              @Value("${app.sso.web-url}") String webUrl) throws Exception {
        http.securityMatcher("/sso/**", "/oauth2/**", "/login/oauth2/**")
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .oauth2Login(login -> login
                        .clientRegistrationRepository(clients)
                        .successHandler((request, response, authentication) -> response.sendRedirect(
                                webUrl + finish(request, authentication, accounts, sessions, audit)))
                        .failureHandler((request, response, error) -> {
                            log.warn("Single sign-on failed: {}", error.getMessage());
                            response.sendRedirect(webUrl + "/?sso_error=1");
                        }));
        return http.build();
    }

    /** Returns the part of the dashboard address to send the browser to. */
    private static String finish(HttpServletRequest request, Authentication authentication,
                                 SsoAccountService accounts, SessionService sessions,
                                 AuditService audit) {
        OidcUser user = (OidcUser) authentication.getPrincipal();
        HttpSession session = request.getSession(false);
        String verifier = session == null ? null : (String) session.getAttribute(SsoController.VERIFIER);
        // The provider session was only needed for the handshake.
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        if (verifier == null) {
            return "/?sso_error=1";
        }
        try {
            String name = accounts.signIn(user.getPreferredUsername(), user.getClaimAsStringList("roles"));
            return "/?sso=" + sessions.ticket(name, verifier);
        } catch (ApiException e) {
            String who = String.valueOf(user.getPreferredUsername());
            who = who.substring(0, Math.min(who.length(), 50));
            audit.record(who, "LOGIN_FAILED", who, e.getMessage());
            return "/?sso_error=1";
        }
    }
}

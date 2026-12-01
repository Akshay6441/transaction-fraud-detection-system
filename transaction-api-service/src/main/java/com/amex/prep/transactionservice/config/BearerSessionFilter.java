package com.amex.prep.transactionservice.config;

import com.amex.prep.transactionservice.service.SessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Accepts the session token of a single sign-on user. Roles are read fresh on every request. */
class BearerSessionFilter extends OncePerRequestFilter {

    private final SessionService sessions;
    private final UserDetailsService users;

    BearerSessionFilter(SessionService sessions, UserDetailsService users) {
        this.sessions = sessions;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            sessions.username(header.substring(7)).ifPresent(this::signIn);
        }
        chain.doFilter(request, response);
    }

    private void signIn(String username) {
        try {
            UserDetails user = users.loadUserByUsername(username);
            if (user.isEnabled()) {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                        user, null, user.getAuthorities()));
                SecurityContextHolder.setContext(context);
            }
        } catch (UsernameNotFoundException e) {
            // The account no longer exists: the request stays unauthenticated.
        }
    }
}

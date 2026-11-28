package com.amex.prep.transactionservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Fixed one-minute window per client address, kept in memory. It runs before
 * authentication so it also slows password guessing. With several instances or
 * behind a proxy, limit at the gateway instead.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RateLimitFilter extends OncePerRequestFilter {

    private final int limit;
    private final Map<String, Integer> counts = new HashMap<>();
    private long window;

    public RateLimitFilter(@Value("${app.rate-limit.requests-per-minute:300}") int limit) {
        this.limit = limit;
    }

    synchronized boolean allow(String client, long nowMillis) {
        long current = nowMillis / 60_000;
        if (current != window) {
            window = current;
            counts.clear();
        }
        return counts.merge(client, 1, Integer::sum) <= limit;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!allow(request.getRemoteAddr(), System.currentTimeMillis())) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            return;
        }
        chain.doFilter(request, response);
    }
}

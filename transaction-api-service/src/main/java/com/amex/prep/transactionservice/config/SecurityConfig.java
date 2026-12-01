package com.amex.prep.transactionservice.config;

import com.amex.prep.transactionservice.service.SessionService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * HTTP Basic for local accounts, or a session token after single sign-on. Two roles.
 * Use HTTPS for anything beyond local development.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionService sessions,
                                                   UserDetailsService users) throws Exception {
        http.csrf(csrf -> csrf.disable()) // stateless API without cookies
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new BearerSessionFilter(sessions, users), BasicAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/actuator/health/**", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/sso").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/sso/session").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/model/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/transactions").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/rules/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/lists").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/lists/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/decisions", "/api/v1/custom-rules")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/custom-rules/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/custom-rules/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/sanctions").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/sanctions/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/users/**", "/api/v1/audit/**").hasRole("ADMIN")
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").hasAnyRole("ANALYST", "ADMIN")
                        .anyRequest().authenticated())
                // No WWW-Authenticate header, so browsers do not open their own login box.
                .httpBasic(basic -> basic.authenticationEntryPoint(
                        (request, response, ex) -> response.setStatus(401)));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.security.cors-origins:http://localhost:5000}") String origins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}

package org.milk13.joint.server.config;

import org.milk13.joint.protocol.ProtocolConstants;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HTTP security rules. Only the endpoints the protocol defines are reachable; everything else is
 * denied. There are no cookies or HTTP sessions: clients prove who they are with the session
 * token from {@code /api/auth/login}, which they send in the first WebSocket message.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF protects browser sessions based on cookies. Joint uses no cookies, so it is not needed.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, ProtocolConstants.REGISTER_PATH, ProtocolConstants.LOGIN_PATH)
                        .permitAll()
                        // The WebSocket handshake is open to everyone; the connection itself is
                        // authenticated by its first message (type "auth"), see ChatWebSocketHandler.
                        .requestMatchers(ProtocolConstants.WEBSOCKET_PATH).permitAll()
                        // Spring Boot renders error responses on /error.
                        .requestMatchers("/error").permitAll()
                        .anyRequest().denyAll());
        return http.build();
    }

    /** BCrypt with the default cost factor 10 (2^10 rounds). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

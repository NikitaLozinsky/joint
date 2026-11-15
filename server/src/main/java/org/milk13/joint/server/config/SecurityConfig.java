package org.milk13.joint.server.config;

import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.server.auth.BearerTokenFilter;
import org.milk13.joint.server.auth.SecurityErrorWriter;
import org.milk13.joint.server.auth.TokenService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/**
 * HTTP security rules. There are no cookies or HTTP sessions: a client proves who it is with
 * the session token from {@code /api/auth/login}, sent as {@code Authorization: Bearer <token>}
 * with REST requests and in the first message of a WebSocket connection.
 *
 * <p>These rules only decide "token or no token". Whether a user may read or change a certain
 * chat is checked where the data is used, in {@code ChatService}.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, TokenService tokens) throws Exception {
        SecurityErrorWriter errors = new SecurityErrorWriter();
        http
                // CSRF protects browser sessions based on cookies. Joint uses no cookies, so it is not needed.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                // Spring Security's own /logout page; Joint has POST /api/auth/logout instead.
                .logout(logout -> logout.disable())
                .addFilterBefore(new BearerTokenFilter(tokens), AnonymousAuthenticationFilter.class)
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, ProtocolConstants.REGISTER_PATH, ProtocolConstants.LOGIN_PATH)
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, ProtocolConstants.SERVER_INFO_PATH).permitAll()
                        // The WebSocket handshake is open to everyone; the connection itself is
                        // authenticated by its first message (type "auth"), see ChatWebSocketHandler.
                        .requestMatchers(ProtocolConstants.WEBSOCKET_PATH).permitAll()
                        // Spring Boot renders error responses on /error.
                        .requestMatchers("/error").permitAll()
                        // Everything else of the API needs a valid token.
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll());
        return http.build();
    }

    /** BCrypt with the default cost factor 10 (2^10 rounds). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

package org.milk13.joint.server.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.milk13.joint.protocol.ProtocolConstants;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates REST requests that carry {@code Authorization: Bearer <token>} with a valid
 * session token. The principal is the {@link User}; the credentials are the token itself (the
 * logout endpoint needs it). Requests without a valid token stay anonymous, and the security
 * rules decide whether that is enough.
 */
public class BearerTokenFilter extends OncePerRequestFilter {

    private final TokenService tokens;

    public BearerTokenFilter(TokenService tokens) {
        this.tokens = tokens;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(ProtocolConstants.AUTHORIZATION_HEADER);
        if (header != null && header.startsWith(ProtocolConstants.BEARER_PREFIX)) {
            String token = header.substring(ProtocolConstants.BEARER_PREFIX.length()).trim();
            Optional<User> user = tokens.findUser(token);
            if (user.isPresent()) {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new PreAuthenticatedAuthenticationToken(
                        user.get(), token, AuthorityUtils.NO_AUTHORITIES));
                SecurityContextHolder.setContext(context);
            }
        }
        chain.doFilter(request, response);
    }
}

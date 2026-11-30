package com.mega.erp.infra.security.config;

import com.mega.erp.infra.security.service.UserPrincipalService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    private final TokenConfig tokenConfig;
    private final UserPrincipalService userPrincipalService;
    private final AuthenticationEntryPoint authenticationEntryPoint;

    public SecurityFilter(
            TokenConfig tokenConfig,
            UserPrincipalService userPrincipalService,
            AuthenticationEntryPoint authenticationEntryPoint
    ) {
        this.tokenConfig = tokenConfig;
        this.userPrincipalService = userPrincipalService;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        var token = this.recoverToken(request);
        if (token != null) {
            try {
                TokenConfig.TokenClaims claims = tokenConfig.validateToken(token);
                AuthConfig principal = userPrincipalService.loadById(claims.userId());
                String currentAuthority = principal.getAuthorities().stream()
                        .map(authority -> authority.getAuthority())
                        .findFirst()
                        .orElseThrow(() -> new BadCredentialsException("Perfil de acesso inválido"));

                if (!principal.isEnabled()
                        || !currentAuthority.equals(claims.authority())) {
                    throw new BadCredentialsException("Token inválido ou utilizador inativo");
                }

                var authentication = new UsernamePasswordAuthenticationToken(
                        principal, null, List.of(new SimpleGrantedAuthority(claims.authority())));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JWTVerificationException | IllegalArgumentException | AuthenticationException exception) {
                SecurityContextHolder.clearContext();
                authenticationEntryPoint.commence(request, response,
                        new BadCredentialsException("Token JWT inválido ou expirado", exception));
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String recoverToken(HttpServletRequest request) {
        var authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        return token.isEmpty() ? null : token;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/api-docs")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui");
    }
}
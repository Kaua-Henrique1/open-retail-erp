package com.mega.erp.infra.security.config;


import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class TokenConfig {

    private static final String ISSUER = "retail-erp-api";
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(2);

    private final String secret;

    public TokenConfig(@Value("${api.security.token.secret}") String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET deve conter pelo menos 32 bytes");
        }
        this.secret = secret;
    }

    public String generateToken(AuthConfig principal) {
        try {
            Instant now = Instant.now();
            return JWT.create()
                    .withIssuer(ISSUER)
                    .withSubject(principal.getId().toString())
                    .withClaim("role", principal.getPerfil().authority())
                    .withIssuedAt(now)
                    .withExpiresAt(now.plus(TOKEN_LIFETIME))
                    .sign(Algorithm.HMAC256(secret));
        } catch (JWTCreationException exception) {
            throw new IllegalStateException("Não foi possível gerar o token JWT", exception);
        }
    }

    public TokenClaims validateToken(String token) {
        DecodedJWT decoded = JWT.require(Algorithm.HMAC256(secret))
                .withIssuer(ISSUER)
                .build()
                .verify(token);

        return new TokenClaims(
                UUID.fromString(decoded.getSubject()),
                decoded.getClaim("role").asString()
        );
    }

    public record TokenClaims(UUID userId, String authority) {
    }
}
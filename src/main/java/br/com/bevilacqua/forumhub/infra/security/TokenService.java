package br.com.bevilacqua.forumhub.infra.security;

import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class TokenService {

    private final Algorithm algorithm;
    private final String issuer;
    private final long expirationHours;

    public TokenService(
            @Value("${api.security.token.secret}") String secret,
            @Value("${api.security.token.issuer:forumhub-api}") String issuer,
            @Value("${api.security.token.expiration-hours:2}") long expirationHours
    ) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET deve ser configurado via variável de ambiente.");
        }
        this.algorithm = Algorithm.HMAC256(secret);
        this.issuer = issuer;
        this.expirationHours = expirationHours;
    }

    public GeneratedToken gerarToken(Usuario usuario) {
        try {
            Instant issuedAt = Instant.now();
            Instant expiresAt = issuedAt.plus(expirationHours, ChronoUnit.HOURS);

            String token = JWT.create()
                    .withIssuer(issuer)
                    .withSubject(usuario.getEmail())
                    .withClaim("uid", usuario.getId())
                    .withIssuedAt(issuedAt)
                    .withExpiresAt(expiresAt)
                    .sign(algorithm);

            return new GeneratedToken(token, expiresAt);
        } catch (JWTCreationException ex) {
            throw new IllegalStateException("Erro ao gerar token JWT", ex);
        }
    }

    public String extrairSubject(String token) {
        return JWT.require(algorithm)
                .withIssuer(issuer)
                .build()
                .verify(token)
                .getSubject();
    }

    public record GeneratedToken(String token, Instant expiresAt) {
    }
}

package br.com.bevilacqua.hotelalura.infra.security;

import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class TokenService {

    public static final String ISSUER = "hotel-alura-api";

    private final Algorithm algorithm;
    private final long expirationHours;

    public TokenService(
            @Value("${api.security.token.secret}") String secret,
            @Value("${api.security.token.expiration-hours:8}") long expirationHours
    ) {
        this.algorithm = Algorithm.HMAC256(secret);
        this.expirationHours = expirationHours;
    }

    public TokenGerado gerarToken(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(expirationHours, ChronoUnit.HOURS);

        String token = JWT.create()
                .withIssuer(ISSUER)
                .withSubject(usuario.getEmail())
                .withClaim("id", usuario.getId())
                .withClaim("nome", usuario.getNome())
                .withClaim("role", usuario.getRole().name())
                .withIssuedAt(agora)
                .withExpiresAt(expiraEm)
                .sign(algorithm);

        return new TokenGerado(token, expiraEm);
    }

    public DecodedJWT validarToken(String token) {
        return JWT.require(algorithm)
                .withIssuer(ISSUER)
                .build()
                .verify(token);
    }

    public String extrairSubject(String token) throws JWTVerificationException {
        return validarToken(token).getSubject();
    }

    public record TokenGerado(String token, Instant expiraEm) {
    }
}

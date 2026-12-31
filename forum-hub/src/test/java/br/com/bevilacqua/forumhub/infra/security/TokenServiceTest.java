package br.com.bevilacqua.forumhub.infra.security;

import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceTest {

    private static final String SECRET = "unit-test-secret-key-with-at-least-32-characters";
    private static final String ISSUER = "forumhub-api";

    private final TokenService tokenService = new TokenService(SECRET, ISSUER, 2);

    @Test
    @DisplayName("Deve gerar token JWT válido e extrair o subject corretamente")
    void deveGerarEValidarToken() {
        Usuario usuario = new Usuario("Ana Silva", "ANA@EXEMPLO.COM", "$2a$10$hash");

        TokenService.GeneratedToken generated = tokenService.gerarToken(usuario);

        assertThat(generated.token()).isNotBlank();
        assertThat(generated.expiresAt()).isAfter(Instant.now());
        assertThat(tokenService.extrairSubject(generated.token())).isEqualTo("ana@exemplo.com");
    }

    @Test
    @DisplayName("Deve rejeitar token expirado lançando TokenExpiredException")
    void deveRejeitarTokenExpirado() {
        String expiredToken = JWT.create()
                .withIssuer(ISSUER)
                .withSubject("ana@exemplo.com")
                .withExpiresAt(Instant.now().minus(5, ChronoUnit.MINUTES))
                .sign(Algorithm.HMAC256(SECRET));

        assertThatThrownBy(() -> tokenService.extrairSubject(expiredToken))
                .isInstanceOf(TokenExpiredException.class);
    }

    @Test
    @DisplayName("Deve rejeitar token malformado ou assinado com outra chave")
    void deveRejeitarTokenInvalido() {
        assertThatThrownBy(() -> tokenService.extrairSubject("token.malformado.invalido"))
                .isInstanceOf(JWTVerificationException.class);

        String wrongKeyToken = JWT.create()
                .withIssuer(ISSUER)
                .withSubject("ana@exemplo.com")
                .withExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .sign(Algorithm.HMAC256("outra-chave-completamente-diferente-123456"));

        assertThatThrownBy(() -> tokenService.extrairSubject(wrongKeyToken))
                .isInstanceOf(JWTVerificationException.class);
    }

    @Test
    @DisplayName("Deve impedir instanciação sem JWT_SECRET configurado")
    void deveFalharSemSecret() {
        assertThatThrownBy(() -> new TokenService("   ", ISSUER, 2))
                .isInstanceOf(IllegalStateException.class);
    }
}

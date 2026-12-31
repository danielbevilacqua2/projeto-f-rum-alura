package br.com.bevilacqua.hotelalura.infra.security;

import br.com.bevilacqua.hotelalura.domain.usuario.Role;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceTest {

    private static final String SECRET = "segredo-de-teste-hotel-alura-2026-forte";

    @Test
    @DisplayName("Deve gerar JWT valido contendo subject, id, nome e role")
    void deveGerarEValidarTokenComClaimsObrigatorias() {
        TokenService tokenService = new TokenService(SECRET, 4);
        Usuario gerente = new Usuario("Maria Gerente", "maria@hotelalura.com", "$2a$10$hash", Role.GERENTE);
        ReflectionTestUtils.setField(gerente, "id", 7L);

        var gerado = tokenService.gerarToken(gerente);
        var decoded = tokenService.validarToken(gerado.token());

        assertThat(decoded.getSubject()).isEqualTo("maria@hotelalura.com");
        assertThat(decoded.getClaim("id").asLong()).isEqualTo(7L);
        assertThat(decoded.getClaim("nome").asString()).isEqualTo("Maria Gerente");
        assertThat(decoded.getClaim("role").asString()).isEqualTo("GERENTE");
        assertThat(gerado.expiraEm()).isNotNull();
    }

    @Test
    @DisplayName("Deve rejeitar token assinado com chave diferente")
    void deveRejeitarTokenComAssinaturaInvalida() {
        TokenService emissor = new TokenService(SECRET, 4);
        TokenService validador = new TokenService("outra-chave-completamente-diferente-2026", 4);
        Usuario func = new Usuario("Carlos", "carlos@hotelalura.com", "$2a$10$hash", Role.FUNCIONARIO);
        ReflectionTestUtils.setField(func, "id", 2L);

        String token = emissor.gerarToken(func).token();

        assertThatThrownBy(() -> validador.validarToken(token))
                .isInstanceOf(JWTVerificationException.class);
    }

    @Test
    @DisplayName("Deve rejeitar token expirado ou malformado")
    void deveRejeitarTokenExpiradoEMalformado() {
        TokenService expiradoService = new TokenService(SECRET, -1);
        Usuario func = new Usuario("Carlos", "carlos@hotelalura.com", "$2a$10$hash", Role.FUNCIONARIO);
        ReflectionTestUtils.setField(func, "id", 2L);

        String tokenExpirado = expiradoService.gerarToken(func).token();

        assertThatThrownBy(() -> expiradoService.validarToken(tokenExpirado))
                .isInstanceOf(JWTVerificationException.class);
        assertThatThrownBy(() -> expiradoService.validarToken("token.malformado"))
                .isInstanceOf(JWTVerificationException.class);
    }
}

package br.com.bevilacqua.hotelalura.service;

import br.com.bevilacqua.hotelalura.domain.usuario.AtualizarStatusUsuarioRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.CriarUsuarioRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.Role;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.infra.exception.BusinessRuleException;
import br.com.bevilacqua.hotelalura.infra.exception.ConflictException;
import br.com.bevilacqua.hotelalura.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    @DisplayName("Deve criar usuario com senha codificada em BCrypt e email normalizado")
    void deveCriarUsuarioComSenhaBCrypt() {
        var req = new CriarUsuarioRequest("Ana Recepção", "  ANA@HotelAlura.com ", "SenhaForte123", Role.FUNCIONARIO);
        when(usuarioRepository.existsByEmailIgnoreCase("ana@hotelalura.com")).thenReturn(false);
        when(passwordEncoder.encode("SenhaForte123")).thenReturn("$2a$10$hashGerado");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 10L);
            return u;
        });

        var resp = usuarioService.criar(req);

        assertThat(resp.id()).isEqualTo(10L);
        assertThat(resp.email()).isEqualTo("ana@hotelalura.com");
        assertThat(resp.role()).isEqualTo(Role.FUNCIONARIO);
        assertThat(resp.ativo()).isTrue();
    }

    @Test
    @DisplayName("Deve lancar ConflictException ao tentar cadastrar email ja existente")
    void deveBloquearEmailDuplicado() {
        var req = new CriarUsuarioRequest("Ana", "ana@hotelalura.com", "SenhaForte123", Role.FUNCIONARIO);
        when(usuarioRepository.existsByEmailIgnoreCase("ana@hotelalura.com")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.criar(req))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Deve bloquear gerente tentando desativar a propria conta")
    void deveBloquearAutodesativacaoDeGerente() {
        Usuario gerente = new Usuario("Gerente", "gerente@hotelalura.com", "$2a$10$hash", Role.GERENTE);
        ReflectionTestUtils.setField(gerente, "id", 1L);

        assertThatThrownBy(() -> usuarioService.alterarStatus(1L, new AtualizarStatusUsuarioRequest(false), gerente))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("própria conta");
    }

    @Test
    @DisplayName("Deve desativar outro usuario com sucesso")
    void deveDesativarOutroUsuario() {
        Usuario gerente = new Usuario("Gerente", "gerente@hotelalura.com", "$2a$10$hash", Role.GERENTE);
        ReflectionTestUtils.setField(gerente, "id", 1L);
        Usuario funcionario = new Usuario("Func", "func@hotelalura.com", "$2a$10$hash", Role.FUNCIONARIO);
        ReflectionTestUtils.setField(funcionario, "id", 2L);

        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(funcionario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        var resp = usuarioService.alterarStatus(2L, new AtualizarStatusUsuarioRequest(false), gerente);
        assertThat(resp.ativo()).isFalse();
    }
}

package br.com.bevilacqua.forumhub.service;

import br.com.bevilacqua.forumhub.domain.resposta.AtualizarRespostaRequest;
import br.com.bevilacqua.forumhub.domain.resposta.CriarRespostaRequest;
import br.com.bevilacqua.forumhub.domain.resposta.Resposta;
import br.com.bevilacqua.forumhub.domain.topico.StatusTopico;
import br.com.bevilacqua.forumhub.domain.topico.Topico;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.infra.exception.ConflictException;
import br.com.bevilacqua.forumhub.infra.exception.ForbiddenActionException;
import br.com.bevilacqua.forumhub.repository.RespostaRepository;
import br.com.bevilacqua.forumhub.repository.TopicoRepository;
import br.com.bevilacqua.forumhub.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RespostaServiceTest {

    @Mock
    private RespostaRepository respostaRepository;

    @Mock
    private TopicoRepository topicoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private RespostaService respostaService;

    @Test
    @DisplayName("Deve bloquear nova resposta com ConflictException quando o tópico estiver FECHADO")
    void deveBloquearRespostaEmTopicoFechado() {
        Usuario autorTopico = usuarioComId(1L, "Alice", "alice@exemplo.com");
        Usuario respondente = usuarioComId(2L, "Bruno", "bruno@exemplo.com");
        Topico topico = topicoComId(10L, autorTopico, StatusTopico.FECHADO);

        when(topicoRepository.findByIdWithAutor(10L)).thenReturn(Optional.of(topico));

        assertThatThrownBy(() -> respostaService.criar(10L, new CriarRespostaRequest("Minha resposta"), respondente))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("fechado");

        verify(respostaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve desmarcar soluções anteriores ao marcar uma nova solução no tópico")
    void deveDesmarcarSolucoesAnterioresEMarcarNovaSolucao() {
        Usuario autorTopico = usuarioComId(1L, "Alice", "alice@exemplo.com");
        Usuario respondente = usuarioComId(2L, "Bruno", "bruno@exemplo.com");
        Topico topico = topicoComId(10L, autorTopico, StatusTopico.ABERTO);
        Resposta resposta = new Resposta("Solução definitiva", topico, respondente);
        ReflectionTestUtils.setField(resposta, "id", 100L);

        when(respostaRepository.findByIdWithAutorAndTopico(100L)).thenReturn(Optional.of(resposta));
        when(respostaRepository.save(any(Resposta.class))).thenAnswer(inv -> inv.getArgument(0));
        when(topicoRepository.save(any(Topico.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = respostaService.marcarComoSolucao(100L, autorTopico);

        verify(respostaRepository).desmarcarOutrasSolucoesDoTopico(10L, 100L);
        assertThat(response.solucao()).isTrue();
        assertThat(topico.getStatus()).isEqualTo(StatusTopico.RESPONDIDO);
    }

    @Test
    @DisplayName("Deve bloquear marcação de solução por usuário que não é autor do tópico")
    void deveBloquearMarcacaoDeSolucaoPorOutroUsuario() {
        Usuario autorTopico = usuarioComId(1L, "Alice", "alice@exemplo.com");
        Usuario respondente = usuarioComId(2L, "Bruno", "bruno@exemplo.com");
        Topico topico = topicoComId(10L, autorTopico, StatusTopico.ABERTO);
        Resposta resposta = new Resposta("Resposta", topico, respondente);
        ReflectionTestUtils.setField(resposta, "id", 100L);

        when(respostaRepository.findByIdWithAutorAndTopico(100L)).thenReturn(Optional.of(resposta));

        assertThatThrownBy(() -> respostaService.marcarComoSolucao(100L, respondente))
                .isInstanceOf(ForbiddenActionException.class);

        verify(respostaRepository, never()).desmarcarOutrasSolucoesDoTopico(any(), any());
    }

    @Test
    @DisplayName("Deve bloquear edição de resposta por usuário que não é autor da resposta")
    void deveBloquearEdicaoDeRespostaPorOutroUsuario() {
        Usuario autorTopico = usuarioComId(1L, "Alice", "alice@exemplo.com");
        Usuario respondente = usuarioComId(2L, "Bruno", "bruno@exemplo.com");
        Topico topico = topicoComId(10L, autorTopico, StatusTopico.ABERTO);
        Resposta resposta = new Resposta("Resposta original", topico, respondente);
        ReflectionTestUtils.setField(resposta, "id", 100L);

        when(respostaRepository.findByIdWithAutorAndTopico(100L)).thenReturn(Optional.of(resposta));

        assertThatThrownBy(() -> respostaService.atualizar(100L, new AtualizarRespostaRequest("Alterado"), autorTopico))
                .isInstanceOf(ForbiddenActionException.class);
    }

    private Usuario usuarioComId(Long id, String nome, String email) {
        Usuario u = new Usuario(nome, email, "$2a$10$hash");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private Topico topicoComId(Long id, Usuario autor, StatusTopico status) {
        Topico t = new Topico("Título", "Mensagem", "Spring Boot", autor);
        ReflectionTestUtils.setField(t, "id", id);
        if (status != StatusTopico.ABERTO) {
            t.atualizar(null, null, null, status);
        }
        return t;
    }
}

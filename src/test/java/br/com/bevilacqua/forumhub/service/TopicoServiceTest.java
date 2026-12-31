package br.com.bevilacqua.forumhub.service;

import br.com.bevilacqua.forumhub.domain.topico.AtualizarTopicoRequest;
import br.com.bevilacqua.forumhub.domain.topico.CriarTopicoRequest;
import br.com.bevilacqua.forumhub.domain.topico.StatusTopico;
import br.com.bevilacqua.forumhub.domain.topico.Topico;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.infra.exception.ConflictException;
import br.com.bevilacqua.forumhub.infra.exception.ForbiddenActionException;
import br.com.bevilacqua.forumhub.infra.exception.ResourceNotFoundException;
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
class TopicoServiceTest {

    @Mock
    private TopicoRepository topicoRepository;

    @Mock
    private RespostaRepository respostaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private TopicoService topicoService;

    @Test
    @DisplayName("Deve criar tópico quando título e mensagem não estiverem duplicados")
    void deveCriarTopicoComSucesso() {
        Usuario autor = usuarioComId(1L, "Maria", "maria@exemplo.com");
        var request = new CriarTopicoRequest("Dúvida Spring", "Como configurar JWT?", "Spring Boot");

        when(topicoRepository.existsByTituloIgnoreCaseAndMensagemIgnoreCase("Dúvida Spring", "Como configurar JWT?"))
                .thenReturn(false);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(autor));
        when(topicoRepository.save(any(Topico.class))).thenAnswer(inv -> {
            Topico t = inv.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 10L);
            return t;
        });

        var response = topicoService.criar(request, autor);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.status()).isEqualTo(StatusTopico.ABERTO);
        assertThat(response.autorNome()).isEqualTo("Maria");
    }

    @Test
    @DisplayName("Deve lançar ConflictException ao tentar cadastrar tópico duplicado")
    void deveBloquearTopicoDuplicado() {
        Usuario autor = usuarioComId(1L, "Maria", "maria@exemplo.com");
        var request = new CriarTopicoRequest("Dúvida Spring", "Como configurar JWT?", "Spring Boot");

        when(topicoRepository.existsByTituloIgnoreCaseAndMensagemIgnoreCase("Dúvida Spring", "Como configurar JWT?"))
                .thenReturn(true);

        assertThatThrownBy(() -> topicoService.criar(request, autor))
                .isInstanceOf(ConflictException.class);

        verify(topicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve bloquear atualização de tópico por outro usuário (anti-IDOR)")
    void deveBloquearAtualizacaoPorOutroUsuario() {
        Usuario autor = usuarioComId(1L, "Maria", "maria@exemplo.com");
        Usuario invasor = usuarioComId(2L, "Carlos", "carlos@exemplo.com");
        Topico topico = new Topico("Título", "Mensagem", "Java", autor);
        ReflectionTestUtils.setField(topico, "id", 10L);

        when(topicoRepository.findByIdWithAutor(10L)).thenReturn(Optional.of(topico));

        var req = new AtualizarTopicoRequest("Alterado", null, null, null);

        assertThatThrownBy(() -> topicoService.atualizar(10L, req, invasor))
                .isInstanceOf(ForbiddenActionException.class);
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException ao detalhar tópico inexistente")
    void deveFalharQuandoTopicoInexistente() {
        when(topicoRepository.findByIdWithAutor(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> topicoService.detalhar(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Usuario usuarioComId(Long id, String nome, String email) {
        Usuario u = new Usuario(nome, email, "$2a$10$hash");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}

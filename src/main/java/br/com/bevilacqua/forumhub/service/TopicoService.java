package br.com.bevilacqua.forumhub.service;

import br.com.bevilacqua.forumhub.domain.topico.AtualizarTopicoRequest;
import br.com.bevilacqua.forumhub.domain.topico.CriarTopicoRequest;
import br.com.bevilacqua.forumhub.domain.topico.Topico;
import br.com.bevilacqua.forumhub.domain.topico.TopicoDetalheResponse;
import br.com.bevilacqua.forumhub.domain.topico.TopicoResumoResponse;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.infra.exception.ConflictException;
import br.com.bevilacqua.forumhub.infra.exception.ForbiddenActionException;
import br.com.bevilacqua.forumhub.infra.exception.ResourceNotFoundException;
import br.com.bevilacqua.forumhub.repository.RespostaRepository;
import br.com.bevilacqua.forumhub.repository.TopicoRepository;
import br.com.bevilacqua.forumhub.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TopicoService {

    private final TopicoRepository topicoRepository;
    private final RespostaRepository respostaRepository;
    private final UsuarioRepository usuarioRepository;

    public TopicoService(
            TopicoRepository topicoRepository,
            RespostaRepository respostaRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.topicoRepository = topicoRepository;
        this.respostaRepository = respostaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public TopicoDetalheResponse criar(CriarTopicoRequest request, Usuario autorAutenticado) {
        String titulo = request.titulo().trim();
        String mensagem = request.mensagem().trim();

        if (topicoRepository.existsByTituloIgnoreCaseAndMensagemIgnoreCase(titulo, mensagem)) {
            throw new ConflictException("Já existe um tópico cadastrado com o mesmo título e mensagem.");
        }

        Usuario autor = usuarioRepository.findById(autorAutenticado.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Autor não encontrado."));

        Topico topico = new Topico(titulo, mensagem, request.curso().trim(), autor);
        Topico salvo = topicoRepository.save(topico);
        return TopicoDetalheResponse.from(salvo, 0L);
    }

    @Transactional(readOnly = true)
    public Page<TopicoResumoResponse> listar(String curso, Integer ano, Pageable pageable) {
        String cursoFiltro = (curso == null || curso.isBlank()) ? null : curso.trim();
        LocalDateTime inicioAno = null;
        LocalDateTime fimAno = null;
        if (ano != null) {
            inicioAno = LocalDateTime.of(ano, 1, 1, 0, 0);
            fimAno = inicioAno.plusYears(1);
        }

        Page<Topico> pagina = topicoRepository.findAllByFiltros(cursoFiltro, inicioAno, fimAno, pageable);
        List<Long> topicoIds = pagina.getContent().stream().map(Topico::getId).toList();

        Map<Long, Long> contagemRespostas = topicoIds.isEmpty()
                ? Collections.emptyMap()
                : respostaRepository.countByTopicoIds(topicoIds).stream()
                .collect(Collectors.toMap(
                        RespostaRepository.TopicoRespostaCount::getTopicoId,
                        RespostaRepository.TopicoRespostaCount::getTotal
                ));

        return pagina.map(topico -> TopicoResumoResponse.from(
                topico,
                contagemRespostas.getOrDefault(topico.getId(), 0L)
        ));
    }

    @Transactional(readOnly = true)
    public TopicoDetalheResponse detalhar(Long id) {
        Topico topico = buscarTopicoOuFalhar(id);
        long totalRespostas = respostaRepository.countByTopicoId(topico.getId());
        return TopicoDetalheResponse.from(topico, totalRespostas);
    }

    @Transactional
    public TopicoDetalheResponse atualizar(Long id, AtualizarTopicoRequest request, Usuario autorAutenticado) {
        Topico topico = buscarTopicoOuFalhar(id);
        validarAutoria(topico, autorAutenticado);

        String novoTitulo = (request.titulo() != null && !request.titulo().isBlank())
                ? request.titulo().trim()
                : topico.getTitulo();
        String novaMensagem = (request.mensagem() != null && !request.mensagem().isBlank())
                ? request.mensagem().trim()
                : topico.getMensagem();

        if (topicoRepository.existsByTituloIgnoreCaseAndMensagemIgnoreCaseAndIdNot(novoTitulo, novaMensagem, id)) {
            throw new ConflictException("Já existe outro tópico cadastrado com o mesmo título e mensagem.");
        }

        topico.atualizar(request.titulo(), request.mensagem(), request.curso(), request.status());
        Topico atualizado = topicoRepository.save(topico);
        long totalRespostas = respostaRepository.countByTopicoId(atualizado.getId());
        return TopicoDetalheResponse.from(atualizado, totalRespostas);
    }

    @Transactional
    public void excluir(Long id, Usuario autorAutenticado) {
        Topico topico = buscarTopicoOuFalhar(id);
        validarAutoria(topico, autorAutenticado);
        topicoRepository.delete(topico);
    }

    private Topico buscarTopicoOuFalhar(Long id) {
        return topicoRepository.findByIdWithAutor(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tópico não encontrado."));
    }

    private void validarAutoria(Topico topico, Usuario usuario) {
        if (!topico.pertenceA(usuario)) {
            throw new ForbiddenActionException("Apenas o autor do tópico pode realizar esta ação.");
        }
    }
}

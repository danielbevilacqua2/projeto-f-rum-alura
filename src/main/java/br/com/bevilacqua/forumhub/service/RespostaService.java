package br.com.bevilacqua.forumhub.service;

import br.com.bevilacqua.forumhub.domain.resposta.AtualizarRespostaRequest;
import br.com.bevilacqua.forumhub.domain.resposta.CriarRespostaRequest;
import br.com.bevilacqua.forumhub.domain.resposta.Resposta;
import br.com.bevilacqua.forumhub.domain.resposta.RespostaResponse;
import br.com.bevilacqua.forumhub.domain.topico.Topico;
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

@Service
public class RespostaService {

    private final RespostaRepository respostaRepository;
    private final TopicoRepository topicoRepository;
    private final UsuarioRepository usuarioRepository;

    public RespostaService(
            RespostaRepository respostaRepository,
            TopicoRepository topicoRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.respostaRepository = respostaRepository;
        this.topicoRepository = topicoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public RespostaResponse criar(Long topicoId, CriarRespostaRequest request, Usuario autorAutenticado) {
        Topico topico = topicoRepository.findByIdWithAutor(topicoId)
                .orElseThrow(() -> new ResourceNotFoundException("Tópico não encontrado."));

        if (topico.estaFechado()) {
            throw new ConflictException("Não é possível responder a um tópico fechado.");
        }

        Usuario autor = usuarioRepository.findById(autorAutenticado.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Autor não encontrado."));

        Resposta resposta = new Resposta(request.mensagem(), topico, autor);
        Resposta salva = respostaRepository.save(resposta);
        return RespostaResponse.from(salva);
    }

    @Transactional(readOnly = true)
    public Page<RespostaResponse> listarPorTopico(Long topicoId, Pageable pageable) {
        if (!topicoRepository.existsById(topicoId)) {
            throw new ResourceNotFoundException("Tópico não encontrado.");
        }
        return respostaRepository.findByTopicoId(topicoId, pageable)
                .map(RespostaResponse::from);
    }

    @Transactional
    public RespostaResponse atualizar(Long respostaId, AtualizarRespostaRequest request, Usuario autorAutenticado) {
        Resposta resposta = buscarRespostaOuFalhar(respostaId);
        if (!resposta.pertenceA(autorAutenticado)) {
            throw new ForbiddenActionException("Apenas o autor da resposta pode editá-la.");
        }

        resposta.atualizarMensagem(request.mensagem());
        Resposta atualizada = respostaRepository.save(resposta);
        return RespostaResponse.from(atualizada);
    }

    @Transactional
    public void excluir(Long respostaId, Usuario autorAutenticado) {
        Resposta resposta = buscarRespostaOuFalhar(respostaId);
        if (!resposta.pertenceA(autorAutenticado)) {
            throw new ForbiddenActionException("Apenas o autor da resposta pode excluí-la.");
        }

        respostaRepository.delete(resposta);
    }

    @Transactional
    public RespostaResponse marcarComoSolucao(Long respostaId, Usuario usuarioAutenticado) {
        Resposta resposta = buscarRespostaOuFalhar(respostaId);
        Topico topico = resposta.getTopico();

        if (!topico.pertenceA(usuarioAutenticado)) {
            throw new ForbiddenActionException("Apenas o autor do tópico pode marcar uma resposta como solução.");
        }

        respostaRepository.desmarcarOutrasSolucoesDoTopico(topico.getId(), resposta.getId());
        resposta.marcarComoSolucao();
        topico.marcarComoRespondido();
        topicoRepository.save(topico);
        Resposta salva = respostaRepository.save(resposta);
        return RespostaResponse.from(salva);
    }

    private Resposta buscarRespostaOuFalhar(Long id) {
        return respostaRepository.findByIdWithAutorAndTopico(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resposta não encontrada."));
    }
}

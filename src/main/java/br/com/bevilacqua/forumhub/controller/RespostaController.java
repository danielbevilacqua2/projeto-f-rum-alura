package br.com.bevilacqua.forumhub.controller;

import br.com.bevilacqua.forumhub.domain.resposta.AtualizarRespostaRequest;
import br.com.bevilacqua.forumhub.domain.resposta.CriarRespostaRequest;
import br.com.bevilacqua.forumhub.domain.resposta.RespostaResponse;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.service.RespostaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@RestController
@Tag(name = "Respostas", description = "CRUD de respostas vinculadas a tópicos e marcação de solução")
public class RespostaController {

    private final RespostaService respostaService;

    public RespostaController(RespostaService respostaService) {
        this.respostaService = respostaService;
    }

    @PostMapping("/topicos/{topicoId}/respostas")
    @Operation(summary = "Criar resposta em tópico", description = "Cria uma resposta vinculada ao tópico informado e ao usuário autenticado.")
    public ResponseEntity<RespostaResponse> criar(
            @PathVariable Long topicoId,
            @RequestBody @Valid CriarRespostaRequest request,
            @AuthenticationPrincipal Usuario autor,
            UriComponentsBuilder uriBuilder
    ) {
        RespostaResponse response = respostaService.criar(topicoId, request, autor);
        URI location = uriBuilder.path("/respostas/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/topicos/{topicoId}/respostas")
    @Operation(summary = "Listar respostas de um tópico", description = "Retorna as respostas vinculadas a um tópico específico.")
    public ResponseEntity<Page<RespostaResponse>> listarPorTopico(
            @PathVariable Long topicoId,
            @PageableDefault(size = 20, sort = "dataCriacao", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(respostaService.listarPorTopico(topicoId, pageable));
    }

    @PutMapping("/respostas/{id}")
    @Operation(summary = "Atualizar resposta", description = "Permite que apenas o autor da resposta edite a mensagem.")
    public ResponseEntity<RespostaResponse> atualizar(
            @PathVariable Long id,
            @RequestBody @Valid AtualizarRespostaRequest request,
            @AuthenticationPrincipal Usuario autor
    ) {
        return ResponseEntity.ok(respostaService.atualizar(id, request, autor));
    }

    @DeleteMapping("/respostas/{id}")
    @Operation(summary = "Excluir resposta", description = "Permite que apenas o autor da resposta a exclua.")
    public ResponseEntity<Void> excluir(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario autor
    ) {
        respostaService.excluir(id, autor);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/respostas/{id}/solucao")
    @Operation(summary = "Marcar resposta como solução", description = "Apenas o autor do tópico pode marcar uma resposta como solução, alterando o status do tópico para RESPONDIDO.")
    public ResponseEntity<RespostaResponse> marcarComoSolucao(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(respostaService.marcarComoSolucao(id, usuario));
    }
}

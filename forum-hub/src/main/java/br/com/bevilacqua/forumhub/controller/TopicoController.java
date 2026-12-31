package br.com.bevilacqua.forumhub.controller;

import br.com.bevilacqua.forumhub.domain.topico.AtualizarTopicoRequest;
import br.com.bevilacqua.forumhub.domain.topico.CriarTopicoRequest;
import br.com.bevilacqua.forumhub.domain.topico.TopicoDetalheResponse;
import br.com.bevilacqua.forumhub.domain.topico.TopicoResumoResponse;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.service.TopicoService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/topicos")
@Tag(name = "Tópicos", description = "CRUD completo de tópicos de discussão com paginação, filtros e controle de autoria")
public class TopicoController {

    private final TopicoService topicoService;

    public TopicoController(TopicoService topicoService) {
        this.topicoService = topicoService;
    }

    @PostMapping
    @Operation(summary = "Criar tópico", description = "Cria um novo tópico vinculado ao usuário autenticado.")
    public ResponseEntity<TopicoDetalheResponse> criar(
            @RequestBody @Valid CriarTopicoRequest request,
            @AuthenticationPrincipal Usuario autor,
            UriComponentsBuilder uriBuilder
    ) {
        TopicoDetalheResponse response = topicoService.criar(request, autor);
        URI location = uriBuilder.path("/topicos/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Listar tópicos", description = "Lista tópicos paginados, ordenados por dataCriacao DESC, com filtros opcionais por curso e ano.")
    public ResponseEntity<Page<TopicoResumoResponse>> listar(
            @RequestParam(required = false) String curso,
            @RequestParam(required = false) Integer ano,
            @PageableDefault(size = 10, sort = "dataCriacao", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(topicoService.listar(curso, ano, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhar tópico", description = "Retorna os detalhes de um tópico pelo ID.")
    public ResponseEntity<TopicoDetalheResponse> detalhar(@PathVariable Long id) {
        return ResponseEntity.ok(topicoService.detalhar(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar tópico", description = "Permite que apenas o autor do tópico atualize título, mensagem, curso ou status.")
    public ResponseEntity<TopicoDetalheResponse> atualizar(
            @PathVariable Long id,
            @RequestBody @Valid AtualizarTopicoRequest request,
            @AuthenticationPrincipal Usuario autor
    ) {
        return ResponseEntity.ok(topicoService.atualizar(id, request, autor));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir tópico", description = "Permite que apenas o autor do tópico o exclua.")
    public ResponseEntity<Void> excluir(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario autor
    ) {
        topicoService.excluir(id, autor);
        return ResponseEntity.noContent().build();
    }
}

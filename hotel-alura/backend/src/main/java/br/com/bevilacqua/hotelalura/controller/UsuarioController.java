package br.com.bevilacqua.hotelalura.controller;

import br.com.bevilacqua.hotelalura.domain.usuario.AtualizarStatusUsuarioRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.CriarUsuarioRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.domain.usuario.UsuarioResponse;
import br.com.bevilacqua.hotelalura.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('GERENTE')")
@Tag(name = "Usuários", description = "Gestão de funcionários e gerentes (restrito a GERENTE)")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    @Operation(summary = "Lista todos os usuários cadastrados (somente GERENTE)")
    public ResponseEntity<List<UsuarioResponse>> listar() {
        return ResponseEntity.ok(usuarioService.listarTodos());
    }

    @PostMapping
    @Operation(summary = "Cadastra um novo funcionário ou gerente (somente GERENTE)")
    public ResponseEntity<UsuarioResponse> criar(
            @RequestBody @Valid CriarUsuarioRequest request,
            UriComponentsBuilder uriBuilder
    ) {
        UsuarioResponse response = usuarioService.criar(request);
        URI location = uriBuilder.path("/api/usuarios/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Ativa ou desativa um usuário preservando o histórico de auditoria (somente GERENTE)")
    public ResponseEntity<UsuarioResponse> alterarStatus(
            @PathVariable Long id,
            @RequestBody @Valid AtualizarStatusUsuarioRequest request,
            @AuthenticationPrincipal Usuario gerenteAutenticado
    ) {
        return ResponseEntity.ok(usuarioService.alterarStatus(id, request, gerenteAutenticado));
    }
}

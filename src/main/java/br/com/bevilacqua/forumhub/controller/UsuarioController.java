package br.com.bevilacqua.forumhub.controller;

import br.com.bevilacqua.forumhub.domain.usuario.AtualizarUsuarioRequest;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.domain.usuario.UsuarioResponse;
import br.com.bevilacqua.forumhub.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/usuarios")
@Tag(name = "Usuários", description = "Gestão do perfil do usuário autenticado")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar próprio perfil", description = "Retorna os dados públicos do usuário autenticado pelo JWT.")
    public ResponseEntity<UsuarioResponse> consultarPerfil(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(usuarioService.consultarPerfil(usuario));
    }

    @PutMapping("/me")
    @Operation(summary = "Atualizar próprio perfil", description = "Atualiza nome e/ou senha (re-hash BCrypt) do usuário autenticado.")
    public ResponseEntity<UsuarioResponse> atualizarPerfil(
            @AuthenticationPrincipal Usuario usuario,
            @RequestBody @Valid AtualizarUsuarioRequest request
    ) {
        return ResponseEntity.ok(usuarioService.atualizarPerfil(usuario, request));
    }

    @DeleteMapping("/me")
    @Operation(summary = "Encerrar própria conta", description = "Exclui a conta do usuário autenticado e seus vínculos.")
    public ResponseEntity<Void> excluirConta(@AuthenticationPrincipal Usuario usuario) {
        usuarioService.excluirConta(usuario);
        return ResponseEntity.noContent().build();
    }
}

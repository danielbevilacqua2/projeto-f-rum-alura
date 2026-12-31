package br.com.bevilacqua.hotelalura.controller;

import br.com.bevilacqua.hotelalura.domain.usuario.AuthResponse;
import br.com.bevilacqua.hotelalura.domain.usuario.LoginRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.domain.usuario.UsuarioResumo;
import br.com.bevilacqua.hotelalura.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Login JWT e dados do usuário autenticado")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Autentica um usuário e retorna JWT contendo id, nome e role")
    public ResponseEntity<AuthResponse> login(@RequestBody @Valid LoginRequest request) {
        return ResponseEntity.ok(authService.autenticar(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Retorna os dados resumidos do usuário autenticado")
    public ResponseEntity<UsuarioResumo> me(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(UsuarioResumo.from(usuario));
    }
}

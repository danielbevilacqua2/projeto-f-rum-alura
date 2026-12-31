package br.com.bevilacqua.forumhub.controller;

import br.com.bevilacqua.forumhub.domain.usuario.AuthResponse;
import br.com.bevilacqua.forumhub.domain.usuario.LoginRequest;
import br.com.bevilacqua.forumhub.domain.usuario.RegistroRequest;
import br.com.bevilacqua.forumhub.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Cadastro público de usuários e emissão de tokens JWT")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @SecurityRequirements
    @Operation(summary = "Cadastrar novo usuário", description = "Cria uma conta com senha em hash BCrypt e retorna os dados públicos + token JWT.")
    public ResponseEntity<AuthResponse> register(@RequestBody @Valid RegistroRequest request) {
        AuthResponse response = authService.registrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Autenticar usuário", description = "Valida e-mail e senha via BCrypt e retorna um token Bearer JWT.")
    public ResponseEntity<AuthResponse> login(@RequestBody @Valid LoginRequest request) {
        AuthResponse response = authService.autenticar(request);
        return ResponseEntity.ok(response);
    }
}

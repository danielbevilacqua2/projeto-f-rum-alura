package br.com.bevilacqua.forumhub.service;

import br.com.bevilacqua.forumhub.domain.usuario.AuthResponse;
import br.com.bevilacqua.forumhub.domain.usuario.LoginRequest;
import br.com.bevilacqua.forumhub.domain.usuario.RegistroRequest;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.infra.exception.ConflictException;
import br.com.bevilacqua.forumhub.infra.security.TokenService;
import br.com.bevilacqua.forumhub.repository.UsuarioRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            TokenService tokenService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest request) {
        String emailNormalizado = Usuario.normalizarEmail(request.email());
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new ConflictException("Já existe um usuário cadastrado com este e-mail.");
        }

        String senhaHash = passwordEncoder.encode(request.senha());
        Usuario novoUsuario = new Usuario(request.nome(), emailNormalizado, senhaHash);
        Usuario salvo = usuarioRepository.save(novoUsuario);

        TokenService.GeneratedToken token = tokenService.gerarToken(salvo);
        return AuthResponse.bearer(salvo, token.token(), token.expiresAt());
    }

    @Transactional(readOnly = true)
    public AuthResponse autenticar(LoginRequest request) {
        String emailNormalizado = Usuario.normalizarEmail(request.email());
        var authToken = new UsernamePasswordAuthenticationToken(emailNormalizado, request.senha());
        Authentication authentication = authenticationManager.authenticate(authToken);

        Usuario usuario = (Usuario) authentication.getPrincipal();
        TokenService.GeneratedToken token = tokenService.gerarToken(usuario);
        return AuthResponse.bearer(usuario, token.token(), token.expiresAt());
    }
}

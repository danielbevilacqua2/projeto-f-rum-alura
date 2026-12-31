package br.com.bevilacqua.hotelalura.service;

import br.com.bevilacqua.hotelalura.domain.usuario.AuthResponse;
import br.com.bevilacqua.hotelalura.domain.usuario.LoginRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.domain.usuario.UsuarioResumo;
import br.com.bevilacqua.hotelalura.infra.security.TokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthService(AuthenticationManager authenticationManager, TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    public AuthResponse autenticar(LoginRequest request) {
        String emailNormalizado = Usuario.normalizarEmail(request.email());
        var authToken = new UsernamePasswordAuthenticationToken(emailNormalizado, request.senha());
        var authentication = authenticationManager.authenticate(authToken);
        Usuario usuario = (Usuario) authentication.getPrincipal();

        TokenService.TokenGerado tokenGerado = tokenService.gerarToken(usuario);
        return new AuthResponse(
                tokenGerado.token(),
                "Bearer",
                tokenGerado.expiraEm(),
                UsuarioResumo.from(usuario)
        );
    }
}

package br.com.bevilacqua.forumhub.infra.security;

import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.repository.UsuarioRepository;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    public static final String AUTH_ERROR_ATTRIBUTE = "forumhub.auth.error";

    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;

    public SecurityFilter(TokenService tokenService, UsuarioRepository usuarioRepository) {
        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String token = extrairBearerToken(request);

        if (token != null) {
            try {
                String subject = tokenService.extrairSubject(token);
                if (subject != null && !subject.isBlank()) {
                    Optional<Usuario> usuarioOpt = usuarioRepository.findByEmailAndAtivoTrue(Usuario.normalizarEmail(subject));
                    if (usuarioOpt.isPresent()) {
                        Usuario usuario = usuarioOpt.get();
                        var authentication = new UsernamePasswordAuthenticationToken(
                                usuario,
                                null,
                                usuario.getAuthorities()
                        );
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    } else {
                        SecurityContextHolder.clearContext();
                        request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Token inválido ou usuário não encontrado.");
                    }
                } else {
                    SecurityContextHolder.clearContext();
                    request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Token JWT inválido.");
                }
            } catch (TokenExpiredException ex) {
                SecurityContextHolder.clearContext();
                request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Token JWT expirado.");
            } catch (JWTVerificationException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
                request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Token JWT inválido ou malformado.");
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extrairBearerToken(HttpServletRequest request) {
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authorizationHeader.substring(7).trim();
        return token.isEmpty() ? null : token;
    }
}

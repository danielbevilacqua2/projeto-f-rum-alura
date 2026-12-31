package br.com.bevilacqua.forumhub.domain.usuario;

import java.time.Instant;

public record AuthResponse(
        UsuarioResponse usuario,
        String token,
        String tipo,
        Instant expiraEm
) {
    public static AuthResponse bearer(Usuario usuario, String token, Instant expiraEm) {
        return new AuthResponse(UsuarioResponse.from(usuario), token, "Bearer", expiraEm);
    }
}

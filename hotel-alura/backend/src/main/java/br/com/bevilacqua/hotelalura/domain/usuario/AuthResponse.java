package br.com.bevilacqua.hotelalura.domain.usuario;

import java.time.Instant;

public record AuthResponse(
        String token,
        String tipo,
        Instant expiraEm,
        UsuarioResumo usuario
) {
}

package br.com.bevilacqua.hotelalura.domain.usuario;

import jakarta.validation.constraints.NotNull;

public record AtualizarStatusUsuarioRequest(
        @NotNull(message = "Status ativo é obrigatório")
        Boolean ativo
) {
}

package br.com.bevilacqua.forumhub.domain.usuario;

import jakarta.validation.constraints.Size;

public record AtualizarUsuarioRequest(
        @Size(min = 2, max = 120, message = "Nome deve ter entre 2 e 120 caracteres")
        String nome,

        @Size(min = 8, max = 100, message = "Nova senha deve ter entre 8 e 100 caracteres")
        String senha
) {
}

package br.com.bevilacqua.forumhub.domain.topico;

import jakarta.validation.constraints.Size;

public record AtualizarTopicoRequest(
        @Size(min = 1, max = 200, message = "Título deve ter entre 1 e 200 caracteres")
        String titulo,

        @Size(min = 1, message = "Mensagem não pode ser vazia")
        String mensagem,

        @Size(min = 1, max = 120, message = "Curso deve ter entre 1 e 120 caracteres")
        String curso,

        StatusTopico status
) {
}

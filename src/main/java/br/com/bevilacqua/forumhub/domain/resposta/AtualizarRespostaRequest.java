package br.com.bevilacqua.forumhub.domain.resposta;

import jakarta.validation.constraints.NotBlank;

public record AtualizarRespostaRequest(
        @NotBlank(message = "Mensagem da resposta é obrigatória")
        String mensagem
) {
}

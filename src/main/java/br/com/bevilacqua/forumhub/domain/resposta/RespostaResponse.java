package br.com.bevilacqua.forumhub.domain.resposta;

import java.time.LocalDateTime;

public record RespostaResponse(
        Long id,
        String mensagem,
        LocalDateTime dataCriacao,
        boolean solucao,
        Long topicoId,
        Long autorId,
        String autorNome
) {
    public static RespostaResponse from(Resposta resposta) {
        return new RespostaResponse(
                resposta.getId(),
                resposta.getMensagem(),
                resposta.getDataCriacao(),
                resposta.isSolucao(),
                resposta.getTopico().getId(),
                resposta.getAutor().getId(),
                resposta.getAutor().getNome()
        );
    }
}

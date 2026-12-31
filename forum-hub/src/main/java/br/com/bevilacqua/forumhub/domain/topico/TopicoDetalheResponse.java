package br.com.bevilacqua.forumhub.domain.topico;

import java.time.LocalDateTime;

public record TopicoDetalheResponse(
        Long id,
        String titulo,
        String mensagem,
        String curso,
        StatusTopico status,
        LocalDateTime dataCriacao,
        Long autorId,
        String autorNome,
        long totalRespostas
) {
    public static TopicoDetalheResponse from(Topico topico, long totalRespostas) {
        return new TopicoDetalheResponse(
                topico.getId(),
                topico.getTitulo(),
                topico.getMensagem(),
                topico.getCurso(),
                topico.getStatus(),
                topico.getDataCriacao(),
                topico.getAutor().getId(),
                topico.getAutor().getNome(),
                totalRespostas
        );
    }
}

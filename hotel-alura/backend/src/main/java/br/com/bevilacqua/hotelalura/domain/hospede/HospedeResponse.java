package br.com.bevilacqua.hotelalura.domain.hospede;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record HospedeResponse(
        Long id,
        String nome,
        String sobrenome,
        String nomeCompleto,
        LocalDate dataNascimento,
        String nacionalidade,
        String telefone,
        Long usuarioId,
        String usuarioNome,
        long totalReservas,
        LocalDateTime dataCriacao
) {
    public static HospedeResponse from(Hospede hospede, long totalReservas) {
        return new HospedeResponse(
                hospede.getId(),
                hospede.getNome(),
                hospede.getSobrenome(),
                hospede.getNomeCompleto(),
                hospede.getDataNascimento(),
                hospede.getNacionalidade(),
                hospede.getTelefone(),
                hospede.getUsuario().getId(),
                hospede.getUsuario().getNome(),
                totalReservas,
                hospede.getDataCriacao()
        );
    }
}

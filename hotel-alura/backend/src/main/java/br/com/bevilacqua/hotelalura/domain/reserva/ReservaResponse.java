package br.com.bevilacqua.hotelalura.domain.reserva;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ReservaResponse(
        Long id,
        String numeroReserva,
        Long hospedeId,
        String hospedeNomeCompleto,
        String hospedeSobrenome,
        LocalDate dataEntrada,
        LocalDate dataSaida,
        long quantidadeDiarias,
        BigDecimal valorDiaria,
        BigDecimal valorTotal,
        FormaPagamento formaPagamento,
        Long usuarioId,
        String usuarioNome,
        LocalDateTime dataCriacao
) {
    public static ReservaResponse from(Reserva reserva) {
        return new ReservaResponse(
                reserva.getId(),
                reserva.getNumeroReserva(),
                reserva.getHospede().getId(),
                reserva.getHospede().getNomeCompleto(),
                reserva.getHospede().getSobrenome(),
                reserva.getDataEntrada(),
                reserva.getDataSaida(),
                reserva.getQuantidadeDiarias(),
                reserva.getValorDiaria(),
                reserva.getValorTotal(),
                reserva.getFormaPagamento(),
                reserva.getUsuario().getId(),
                reserva.getUsuario().getNome(),
                reserva.getDataCriacao()
        );
    }
}

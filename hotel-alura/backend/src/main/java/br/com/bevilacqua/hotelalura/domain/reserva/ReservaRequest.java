package br.com.bevilacqua.hotelalura.domain.reserva;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReservaRequest(
        @NotNull(message = "Hóspede é obrigatório")
        Long hospedeId,

        @NotNull(message = "Data de entrada é obrigatória")
        LocalDate dataEntrada,

        @NotNull(message = "Data de saída é obrigatória")
        LocalDate dataSaida,

        @DecimalMin(value = "0.01", message = "Valor da diária deve ser maior que zero")
        BigDecimal valorDiaria,

        @NotNull(message = "Forma de pagamento é obrigatória")
        FormaPagamento formaPagamento
) {
}

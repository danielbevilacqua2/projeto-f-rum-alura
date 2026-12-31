package br.com.bevilacqua.hotelalura.domain.reserva;

import br.com.bevilacqua.hotelalura.infra.exception.BusinessRuleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
public class CalculadoraDiarias {

    private final BigDecimal valorDiariaPadrao;

    public CalculadoraDiarias(@Value("${hotel.reserva.valor-diaria-padrao:250.00}") BigDecimal valorDiariaPadrao) {
        this.valorDiariaPadrao = valorDiariaPadrao.setScale(2, RoundingMode.HALF_UP);
    }

    public ResultadoCalculo calcular(LocalDate dataEntrada, LocalDate dataSaida, BigDecimal valorDiariaInformado) {
        if (dataEntrada == null || dataSaida == null) {
            throw new BusinessRuleException("As datas de entrada e saída são obrigatórias.");
        }
        if (!dataSaida.isAfter(dataEntrada)) {
            throw new BusinessRuleException("A data de saída deve ser posterior à data de entrada (mínimo de 1 diária).");
        }

        BigDecimal diariaEfetiva = (valorDiariaInformado != null ? valorDiariaInformado : valorDiariaPadrao)
                .setScale(2, RoundingMode.HALF_UP);

        if (diariaEfetiva.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("O valor da diária deve ser maior que zero.");
        }

        long dias = ChronoUnit.DAYS.between(dataEntrada, dataSaida);
        BigDecimal valorTotal = diariaEfetiva
                .multiply(BigDecimal.valueOf(dias))
                .setScale(2, RoundingMode.HALF_UP);

        return new ResultadoCalculo(dias, diariaEfetiva, valorTotal);
    }

    public BigDecimal getValorDiariaPadrao() {
        return valorDiariaPadrao;
    }

    public record ResultadoCalculo(long quantidadeDiarias, BigDecimal valorDiaria, BigDecimal valorTotal) {
    }
}

package br.com.bevilacqua.hotelalura.domain.reserva;

import br.com.bevilacqua.hotelalura.infra.exception.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CalculadoraDiariasTest {

    private CalculadoraDiarias calculadora;

    @BeforeEach
    void setUp() {
        calculadora = new CalculadoraDiarias(new BigDecimal("250.00"));
    }

    @Test
    @DisplayName("Deve calcular 3 diarias de 10/05 a 13/05 com diaria de R$ 250,00 resultando em 750.00")
    void deveCalcularTresDiariasComSucesso() {
        var resultado = calculadora.calcular(
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 5, 13),
                new BigDecimal("250.00")
        );

        assertThat(resultado.quantidadeDiarias()).isEqualTo(3L);
        assertThat(resultado.valorDiaria()).isEqualByComparingTo("250.00");
        assertThat(resultado.valorTotal()).isEqualByComparingTo("750.00");
    }

    @Test
    @DisplayName("Deve usar valor da diaria padrao quando valorDiaria informado for nulo")
    void deveUsarValorDiariaPadraoQuandoNulo() {
        var resultado = calculadora.calcular(
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 3),
                null
        );

        assertThat(resultado.quantidadeDiarias()).isEqualTo(2L);
        assertThat(resultado.valorDiaria()).isEqualByComparingTo("250.00");
        assertThat(resultado.valorTotal()).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("Deve calcular com precisao BigDecimal para diaria customizada com centavos")
    void deveCalcularComCentavosEmBigDecimal() {
        var resultado = calculadora.calcular(
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 7, 4),
                new BigDecimal("319.95")
        );

        assertThat(resultado.quantidadeDiarias()).isEqualTo(3L);
        assertThat(resultado.valorTotal()).isEqualByComparingTo("959.85");
    }

    @Test
    @DisplayName("Deve rejeitar dataSaida igual a dataEntrada (RI-004)")
    void deveRejeitarDataSaidaIgualADataEntrada() {
        LocalDate data = LocalDate.of(2026, 5, 10);

        assertThatThrownBy(() -> calculadora.calcular(data, data, new BigDecimal("250.00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("posterior");
    }

    @Test
    @DisplayName("Deve rejeitar dataSaida anterior a dataEntrada (RI-004)")
    void deveRejeitarDataSaidaAnteriorADataEntrada() {
        assertThatThrownBy(() -> calculadora.calcular(
                LocalDate.of(2026, 5, 15),
                LocalDate.of(2026, 5, 10),
                new BigDecimal("250.00")
        ))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("posterior");
    }

    @Test
    @DisplayName("Deve rejeitar valorDiaria igual a zero ou negativo (RI-004)")
    void deveRejeitarValorDiariaZeroOuNegativo() {
        LocalDate entrada = LocalDate.of(2026, 5, 10);
        LocalDate saida = LocalDate.of(2026, 5, 12);

        assertThatThrownBy(() -> calculadora.calcular(entrada, saida, BigDecimal.ZERO))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("maior que zero");

        assertThatThrownBy(() -> calculadora.calcular(entrada, saida, new BigDecimal("-100.00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("maior que zero");
    }
}

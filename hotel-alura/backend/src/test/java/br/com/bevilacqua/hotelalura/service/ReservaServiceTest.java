package br.com.bevilacqua.hotelalura.service;

import br.com.bevilacqua.hotelalura.domain.hospede.Hospede;
import br.com.bevilacqua.hotelalura.domain.reserva.CalculadoraDiarias;
import br.com.bevilacqua.hotelalura.domain.reserva.FormaPagamento;
import br.com.bevilacqua.hotelalura.domain.reserva.Reserva;
import br.com.bevilacqua.hotelalura.domain.reserva.ReservaRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.Role;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.infra.exception.ResourceNotFoundException;
import br.com.bevilacqua.hotelalura.repository.HospedeRepository;
import br.com.bevilacqua.hotelalura.repository.ReservaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private HospedeRepository hospedeRepository;

    private ReservaService reservaService;

    @BeforeEach
    void setUp() {
        reservaService = new ReservaService(
                reservaRepository,
                hospedeRepository,
                new CalculadoraDiarias(new BigDecimal("250.00"))
        );
    }

    @Test
    @DisplayName("Deve criar reserva com numero numerico unico e valorTotal calculado em BigDecimal")
    void deveCriarReservaCalculandoValorTotalENumeroUnico() {
        Usuario user = new Usuario("Gerente", "gerente@hotelalura.com", "hash", Role.GERENTE);
        ReflectionTestUtils.setField(user, "id", 1L);
        Hospede hospede = new Hospede("Marina", "Oliveira", LocalDate.of(1992, 3, 20), "Brasileira", "(11) 99999-1111", user);
        ReflectionTestUtils.setField(hospede, "id", 4L);

        when(hospedeRepository.findById(4L)).thenReturn(Optional.of(hospede));
        when(reservaRepository.findUltimoNumeroReservaDoAno(anyString())).thenReturn(Optional.empty());
        when(reservaRepository.existsByNumeroReserva(anyString())).thenReturn(false);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> {
            Reserva r = inv.getArgument(0);
            ReflectionTestUtils.setField(r, "id", 12L);
            return r;
        });

        var req = new ReservaRequest(
                4L,
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 5, 13),
                new BigDecimal("250.00"),
                FormaPagamento.PIX
        );

        var resp = reservaService.criar(req, user);

        assertThat(resp.id()).isEqualTo(12L);
        assertThat(resp.numeroReserva()).matches("^\\d{10}$");
        assertThat(resp.quantidadeDiarias()).isEqualTo(3L);
        assertThat(resp.valorTotal()).isEqualByComparingTo("750.00");
        assertThat(resp.usuarioId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Deve lancar ResourceNotFoundException ao criar reserva para hospede inexistente")
    void deveLancarNotFoundQuandoHospedeNaoExiste() {
        Usuario user = new Usuario("Gerente", "gerente@hotelalura.com", "hash", Role.GERENTE);
        when(hospedeRepository.findById(999L)).thenReturn(Optional.empty());

        var req = new ReservaRequest(
                999L,
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 5, 13),
                new BigDecimal("250.00"),
                FormaPagamento.PIX
        );

        assertThatThrownBy(() -> reservaService.criar(req, user))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

package br.com.bevilacqua.hotelalura.service;

import br.com.bevilacqua.hotelalura.domain.hospede.Hospede;
import br.com.bevilacqua.hotelalura.domain.usuario.Role;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.infra.exception.ConflictException;
import br.com.bevilacqua.hotelalura.infra.exception.ResourceNotFoundException;
import br.com.bevilacqua.hotelalura.repository.HospedeRepository;
import br.com.bevilacqua.hotelalura.repository.ReservaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HospedeServiceTest {

    @Mock
    private HospedeRepository hospedeRepository;

    @Mock
    private ReservaRepository reservaRepository;

    @InjectMocks
    private HospedeService hospedeService;

    @Test
    @DisplayName("Deve bloquear exclusao de hospede com reservas vinculadas com ConflictException (RF-002)")
    void deveBloquearExclusaoQuandoHouverReservas() {
        Usuario u = new Usuario("Gerente", "g@hotelalura.com", "hash", Role.GERENTE);
        Hospede h = new Hospede("João", "Silva", LocalDate.of(1990, 1, 10), "Brasileira", "(11) 98888-7777", u);
        ReflectionTestUtils.setField(h, "id", 5L);

        when(hospedeRepository.findById(5L)).thenReturn(Optional.of(h));
        when(reservaRepository.existsByHospedeId(5L)).thenReturn(true);

        assertThatThrownBy(() -> hospedeService.excluir(5L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("reservas vinculadas");
    }

    @Test
    @DisplayName("Deve excluir hospede sem reservas vinculadas")
    void deveExcluirHospedeSemReservas() {
        Usuario u = new Usuario("Gerente", "g@hotelalura.com", "hash", Role.GERENTE);
        Hospede h = new Hospede("João", "Silva", LocalDate.of(1990, 1, 10), "Brasileira", "(11) 98888-7777", u);
        ReflectionTestUtils.setField(h, "id", 5L);

        when(hospedeRepository.findById(5L)).thenReturn(Optional.of(h));
        when(reservaRepository.existsByHospedeId(5L)).thenReturn(false);

        hospedeService.excluir(5L);

        verify(hospedeRepository).delete(h);
    }

    @Test
    @DisplayName("Deve lancar ResourceNotFoundException ao excluir hospede inexistente")
    void deveLancarNotFoundParaHospedeInexistente() {
        when(hospedeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> hospedeService.excluir(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

package br.com.bevilacqua.hotelalura.service;

import br.com.bevilacqua.hotelalura.domain.hospede.Hospede;
import br.com.bevilacqua.hotelalura.domain.reserva.CalculadoraDiarias;
import br.com.bevilacqua.hotelalura.domain.reserva.Reserva;
import br.com.bevilacqua.hotelalura.domain.reserva.ReservaRequest;
import br.com.bevilacqua.hotelalura.domain.reserva.ReservaResponse;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.infra.exception.ResourceNotFoundException;
import br.com.bevilacqua.hotelalura.repository.HospedeRepository;
import br.com.bevilacqua.hotelalura.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class ReservaService {

    private static final Pattern APENAS_DIGITOS = Pattern.compile("^\\d+$");

    private final ReservaRepository reservaRepository;
    private final HospedeRepository hospedeRepository;
    private final CalculadoraDiarias calculadoraDiarias;

    public ReservaService(
            ReservaRepository reservaRepository,
            HospedeRepository hospedeRepository,
            CalculadoraDiarias calculadoraDiarias
    ) {
        this.reservaRepository = reservaRepository;
        this.hospedeRepository = hospedeRepository;
        this.calculadoraDiarias = calculadoraDiarias;
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> listar(String termo) {
        String filtro = termo == null ? "" : termo.trim();
        List<Reserva> reservas;

        if (filtro.isEmpty()) {
            reservas = reservaRepository.findAllByOrderByIdDesc();
        } else if (APENAS_DIGITOS.matcher(filtro).matches()) {
            Long idExato = parseLongSeguro(filtro);
            reservas = reservaRepository.buscarPorTermoNumerico(filtro, idExato);
        } else {
            reservas = reservaRepository.buscarPorSobrenome(filtro);
        }

        return reservas.stream().map(ReservaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ReservaResponse buscarPorId(Long id) {
        Reserva reserva = reservaRepository.findDetalheById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva não encontrada."));
        return ReservaResponse.from(reserva);
    }

    @Transactional
    public ReservaResponse criar(ReservaRequest request, Usuario usuarioAutenticado) {
        Hospede hospede = hospedeRepository.findById(request.hospedeId())
                .orElseThrow(() -> new ResourceNotFoundException("Hóspede informado não foi encontrado."));

        CalculadoraDiarias.ResultadoCalculo calculo = calculadoraDiarias.calcular(
                request.dataEntrada(),
                request.dataSaida(),
                request.valorDiaria()
        );

        String numeroReserva = gerarNumeroReservaUnico();

        Reserva reserva = new Reserva(
                numeroReserva,
                hospede,
                request.dataEntrada(),
                request.dataSaida(),
                calculo.valorDiaria(),
                calculo.valorTotal(),
                request.formaPagamento(),
                usuarioAutenticado
        );

        Reserva salva = reservaRepository.save(reserva);
        return ReservaResponse.from(salva);
    }

    @Transactional
    public ReservaResponse atualizar(Long id, ReservaRequest request) {
        Reserva reserva = reservaRepository.findDetalheById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva não encontrada."));

        Hospede hospede = hospedeRepository.findById(request.hospedeId())
                .orElseThrow(() -> new ResourceNotFoundException("Hóspede informado não foi encontrado."));

        CalculadoraDiarias.ResultadoCalculo calculo = calculadoraDiarias.calcular(
                request.dataEntrada(),
                request.dataSaida(),
                request.valorDiaria()
        );

        reserva.atualizar(
                hospede,
                request.dataEntrada(),
                request.dataSaida(),
                calculo.valorDiaria(),
                calculo.valorTotal(),
                request.formaPagamento()
        );

        Reserva salva = reservaRepository.save(reserva);
        return ReservaResponse.from(salva);
    }

    @Transactional
    public void excluir(Long id) {
        Reserva reserva = reservaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva não encontrada."));
        reservaRepository.delete(reserva);
    }

    private String gerarNumeroReservaUnico() {
        String prefixoAno = String.valueOf(Year.now().getValue());
        long proximoSequencial = reservaRepository.findUltimoNumeroReservaDoAno(prefixoAno)
                .map(ultimo -> {
                    if (ultimo.length() > prefixoAno.length()) {
                        String parteSeq = ultimo.substring(prefixoAno.length());
                        Long parsed = parseLongSeguro(parteSeq);
                        return parsed != null ? parsed + 1 : 1L;
                    }
                    return 1L;
                })
                .orElse(1L);

        String candidato = formatarNumeroReserva(prefixoAno, proximoSequencial);
        while (reservaRepository.existsByNumeroReserva(candidato)) {
            proximoSequencial++;
            candidato = formatarNumeroReserva(prefixoAno, proximoSequencial);
        }
        return candidato;
    }

    private String formatarNumeroReserva(String prefixoAno, long sequencial) {
        return prefixoAno + String.format("%06d", sequencial);
    }

    private Long parseLongSeguro(String valor) {
        try {
            return Long.parseLong(valor);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}

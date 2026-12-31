package br.com.bevilacqua.hotelalura.service;

import br.com.bevilacqua.hotelalura.domain.hospede.Hospede;
import br.com.bevilacqua.hotelalura.domain.hospede.HospedeRequest;
import br.com.bevilacqua.hotelalura.domain.hospede.HospedeResponse;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.infra.exception.ConflictException;
import br.com.bevilacqua.hotelalura.infra.exception.ResourceNotFoundException;
import br.com.bevilacqua.hotelalura.repository.HospedeRepository;
import br.com.bevilacqua.hotelalura.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HospedeService {

    private final HospedeRepository hospedeRepository;
    private final ReservaRepository reservaRepository;

    public HospedeService(HospedeRepository hospedeRepository, ReservaRepository reservaRepository) {
        this.hospedeRepository = hospedeRepository;
        this.reservaRepository = reservaRepository;
    }

    @Transactional(readOnly = true)
    public List<HospedeResponse> listar(String termo) {
        String filtro = termo == null ? "" : termo.trim();
        List<Hospede> hospedes = filtro.isEmpty()
                ? hospedeRepository.findAllByOrderByIdDesc()
                : hospedeRepository.buscarPorTermo(filtro);

        Map<Long, Long> contagemPorHospede = new HashMap<>();
        for (Object[] row : reservaRepository.contarReservasPorHospede()) {
            contagemPorHospede.put((Long) row[0], (Long) row[1]);
        }

        return hospedes.stream()
                .map(h -> HospedeResponse.from(h, contagemPorHospede.getOrDefault(h.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public HospedeResponse buscarPorId(Long id) {
        Hospede hospede = hospedeRepository.findWithUsuarioById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hóspede não encontrado."));
        long totalReservas = reservaRepository.countByHospedeId(id);
        return HospedeResponse.from(hospede, totalReservas);
    }

    @Transactional
    public HospedeResponse criar(HospedeRequest request, Usuario usuarioAutenticado) {
        Hospede hospede = new Hospede(
                request.nome(),
                request.sobrenome(),
                request.dataNascimento(),
                request.nacionalidade(),
                request.telefone(),
                usuarioAutenticado
        );
        Hospede salvo = hospedeRepository.save(hospede);
        return HospedeResponse.from(salvo, 0L);
    }

    @Transactional
    public HospedeResponse atualizar(Long id, HospedeRequest request) {
        Hospede hospede = hospedeRepository.findWithUsuarioById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hóspede não encontrado."));
        hospede.atualizar(
                request.nome(),
                request.sobrenome(),
                request.dataNascimento(),
                request.nacionalidade(),
                request.telefone()
        );
        Hospede salvo = hospedeRepository.save(hospede);
        long totalReservas = reservaRepository.countByHospedeId(id);
        return HospedeResponse.from(salvo, totalReservas);
    }

    @Transactional
    public void excluir(Long id) {
        Hospede hospede = hospedeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hóspede não encontrado."));

        if (reservaRepository.existsByHospedeId(id)) {
            throw new ConflictException("Não é possível excluir o hóspede pois existem reservas vinculadas. Exclua as reservas primeiro.");
        }

        hospedeRepository.delete(hospede);
    }
}

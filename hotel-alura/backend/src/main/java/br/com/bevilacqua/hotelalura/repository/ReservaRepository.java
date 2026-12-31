package br.com.bevilacqua.hotelalura.repository;

import br.com.bevilacqua.hotelalura.domain.reserva.Reserva;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    boolean existsByHospedeId(Long hospedeId);

    boolean existsByNumeroReserva(String numeroReserva);

    @Query("SELECT r.hospede.id, COUNT(r.id) FROM Reserva r GROUP BY r.hospede.id")
    List<Object[]> contarReservasPorHospede();

    long countByHospedeId(Long hospedeId);

    @Query("SELECT MAX(r.numeroReserva) FROM Reserva r WHERE r.numeroReserva LIKE CONCAT(:prefixoAno, '%')")
    Optional<String> findUltimoNumeroReservaDoAno(@Param("prefixoAno") String prefixoAno);

    @EntityGraph(attributePaths = {"hospede", "usuario"})
    List<Reserva> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"hospede", "usuario"})
    @Query("""
            SELECT r FROM Reserva r
            JOIN r.hospede h
            WHERE r.numeroReserva LIKE CONCAT('%', :termoNumerico, '%')
               OR (:idExato IS NOT NULL AND r.id = :idExato)
            ORDER BY r.id DESC
            """)
    List<Reserva> buscarPorTermoNumerico(@Param("termoNumerico") String termoNumerico, @Param("idExato") Long idExato);

    @EntityGraph(attributePaths = {"hospede", "usuario"})
    @Query("""
            SELECT r FROM Reserva r
            JOIN r.hospede h
            WHERE LOWER(h.sobrenome) LIKE LOWER(CONCAT('%', :termo, '%'))
            ORDER BY r.id DESC
            """)
    List<Reserva> buscarPorSobrenome(@Param("termo") String termo);

    @EntityGraph(attributePaths = {"hospede", "usuario"})
    Optional<Reserva> findDetalheById(Long id);
}

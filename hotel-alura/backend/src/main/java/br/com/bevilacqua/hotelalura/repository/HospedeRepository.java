package br.com.bevilacqua.hotelalura.repository;

import br.com.bevilacqua.hotelalura.domain.hospede.Hospede;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HospedeRepository extends JpaRepository<Hospede, Long> {

    @EntityGraph(attributePaths = "usuario")
    List<Hospede> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = "usuario")
    @Query("""
            SELECT h FROM Hospede h
            WHERE LOWER(h.sobrenome) LIKE LOWER(CONCAT('%', :termo, '%'))
               OR LOWER(h.nome) LIKE LOWER(CONCAT('%', :termo, '%'))
            ORDER BY h.id DESC
            """)
    List<Hospede> buscarPorTermo(@Param("termo") String termo);

    @EntityGraph(attributePaths = "usuario")
    Optional<Hospede> findWithUsuarioById(Long id);
}

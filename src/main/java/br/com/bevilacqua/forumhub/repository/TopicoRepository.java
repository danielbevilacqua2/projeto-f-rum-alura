package br.com.bevilacqua.forumhub.repository;

import br.com.bevilacqua.forumhub.domain.topico.Topico;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TopicoRepository extends JpaRepository<Topico, Long> {

    boolean existsByTituloIgnoreCaseAndMensagemIgnoreCase(String titulo, String mensagem);

    boolean existsByTituloIgnoreCaseAndMensagemIgnoreCaseAndIdNot(String titulo, String mensagem, Long id);

    @EntityGraph(attributePaths = {"autor"})
    @Query("SELECT t FROM Topico t WHERE t.id = :id")
    Optional<Topico> findByIdWithAutor(@Param("id") Long id);

    @EntityGraph(attributePaths = {"autor"})
    @Query("""
            SELECT t FROM Topico t
            WHERE (:curso IS NULL OR LOWER(t.curso) LIKE LOWER(CONCAT('%', :curso, '%')))
              AND (:inicioAno IS NULL OR t.dataCriacao >= :inicioAno)
              AND (:fimAno IS NULL OR t.dataCriacao < :fimAno)
            """)
    Page<Topico> findAllByFiltros(
            @Param("curso") String curso,
            @Param("inicioAno") LocalDateTime inicioAno,
            @Param("fimAno") LocalDateTime fimAno,
            Pageable pageable
    );
}

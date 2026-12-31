package br.com.bevilacqua.forumhub.repository;

import br.com.bevilacqua.forumhub.domain.resposta.Resposta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RespostaRepository extends JpaRepository<Resposta, Long> {

    @EntityGraph(attributePaths = {"autor", "topico"})
    Page<Resposta> findByTopicoId(Long topicoId, Pageable pageable);

    @EntityGraph(attributePaths = {"autor", "topico", "topico.autor"})
    @Query("SELECT r FROM Resposta r WHERE r.id = :id")
    Optional<Resposta> findByIdWithAutorAndTopico(@Param("id") Long id);

    long countByTopicoId(Long topicoId);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Resposta r
            SET r.solucao = false
            WHERE r.topico.id = :topicoId
              AND r.solucao = true
              AND r.id <> :respostaId
            """)
    int desmarcarOutrasSolucoesDoTopico(
            @Param("topicoId") Long topicoId,
            @Param("respostaId") Long respostaId
    );

    @Query("""
            SELECT r.topico.id AS topicoId, COUNT(r.id) AS total
            FROM Resposta r
            WHERE r.topico.id IN :topicoIds
            GROUP BY r.topico.id
            """)
    List<TopicoRespostaCount> countByTopicoIds(@Param("topicoIds") Collection<Long> topicoIds);

    interface TopicoRespostaCount {
        Long getTopicoId();
        Long getTotal();
    }
}

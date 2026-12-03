package br.com.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.ifce.eventif.entity.Inscricao;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

    long countByAtividadeId(Long atividadeId);

    boolean existsByAtividadeId(Long atividadeId);

    boolean existsByAtividadeEventoId(Long eventoId);

    @Query("""
            SELECT i FROM Inscricao i
            JOIN FETCH i.atividade a
            JOIN FETCH a.evento e
            JOIN FETCH e.categoria
            WHERE i.usuario.id = :usuarioId
            ORDER BY e.dataInicio DESC, a.inicio ASC
            """)
    List<Inscricao> findByUsuarioIdWithDetalhes(@Param("usuarioId") Long usuarioId);

    @Query("""
            SELECT i FROM Inscricao i
            JOIN FETCH i.usuario u
            WHERE i.atividade.id = :atividadeId
            ORDER BY u.nome ASC
            """)
    List<Inscricao> findByAtividadeIdWithUsuario(@Param("atividadeId") Long atividadeId);

    @Query("""
            SELECT i FROM Inscricao i
            JOIN FETCH i.atividade a
            WHERE i.usuario.id = :usuarioId
              AND a.evento.id = :eventoId
              AND i.presente = true
            ORDER BY a.inicio ASC
            """)
    List<Inscricao> findPresentesByUsuarioAndEvento(@Param("usuarioId") Long usuarioId, @Param("eventoId") Long eventoId);

    @Query("SELECT i FROM Inscricao i JOIN FETCH i.atividade a WHERE i.usuario.id = :usuarioId")
    List<Inscricao> findByUsuarioIdWithAtividade(@Param("usuarioId") Long usuarioId);

    @EntityGraph(attributePaths = {"usuario", "atividade", "atividade.evento"})
    Optional<Inscricao> findWithDetalhesById(Long id);
}

package br.com.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.StatusEvento;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    List<Evento> findByStatus(StatusEvento status);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Page<Evento> findByStatusOrderByDataInicioAsc(StatusEvento status, Pageable pageable);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Page<Evento> findByStatusAndCategoriaIdOrderByDataInicioAsc(StatusEvento status, Long categoriaId, Pageable pageable);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    List<Evento> findByOrganizadorIdOrderByDataInicioDesc(Long organizadorId);

    @EntityGraph(attributePaths = {"categoria", "organizador"})
    Optional<Evento> findWithDetalhesById(Long id);

    boolean existsByCategoriaId(Long categoriaId);

    long countByCategoriaId(Long categoriaId);
}

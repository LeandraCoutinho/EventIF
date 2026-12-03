package br.com.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.ifce.eventif.entity.Atividade;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    List<Atividade> findByEventoIdOrderByInicioAsc(Long eventoId);

    @EntityGraph(attributePaths = {"evento", "evento.organizador"})
    Optional<Atividade> findWithEventoById(Long id);

    long countByEventoId(Long eventoId);
}

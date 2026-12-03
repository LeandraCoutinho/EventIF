package br.com.ifce.eventif.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.ifce.eventif.entity.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    List<Categoria> findAllByOrderByNomeAsc();

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}

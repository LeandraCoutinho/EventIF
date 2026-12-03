package br.com.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.ifce.eventif.entity.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    @Query("SELECT u FROM Usuario u LEFT JOIN FETCH u.perfis WHERE u.email = :email")
    Optional<Usuario> findByEmailWithPerfis(@Param("email") String email);

    boolean existsByEmail(String email);

    @Query("SELECT DISTINCT u FROM Usuario u LEFT JOIN FETCH u.perfis ORDER BY u.nome ASC")
    List<Usuario> findAllWithPerfisOrderByNomeAsc();
}

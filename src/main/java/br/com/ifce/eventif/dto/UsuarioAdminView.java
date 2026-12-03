package br.com.ifce.eventif.dto;

import java.util.List;

public record UsuarioAdminView(
        Long id,
        String nome,
        String email,
        boolean ativo,
        boolean organizador,
        boolean admin,
        List<String> perfisExibicao) {
}

package br.com.ifce.eventif.dto;

import java.time.LocalDate;

import br.com.ifce.eventif.entity.StatusEvento;

public record EventoOrganizadorView(
        Long id,
        String titulo,
        String categoriaNome,
        String local,
        LocalDate dataInicio,
        LocalDate dataFim,
        StatusEvento status,
        long totalAtividades) {
}

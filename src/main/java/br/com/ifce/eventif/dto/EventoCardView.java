package br.com.ifce.eventif.dto;

import java.time.LocalDate;

import br.com.ifce.eventif.entity.StatusEvento;

public record EventoCardView(
        Long id,
        String titulo,
        String descricao,
        String local,
        LocalDate dataInicio,
        LocalDate dataFim,
        StatusEvento status,
        String categoriaNome,
        String organizadorNome,
        long totalAtividades) {
}

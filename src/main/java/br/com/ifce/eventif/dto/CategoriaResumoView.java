package br.com.ifce.eventif.dto;

public record CategoriaResumoView(
        Long id,
        String nome,
        long totalEventos) {
}

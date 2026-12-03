package br.com.ifce.eventif.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import br.com.ifce.eventif.entity.StatusEvento;
import br.com.ifce.eventif.entity.TipoAtividade;

public record InscricoesPorEventoView(
        Long eventoId,
        String eventoTitulo,
        String categoriaNome,
        String local,
        LocalDate dataInicio,
        LocalDate dataFim,
        StatusEvento statusEvento,
        boolean certificadoDisponivel,
        int cargaHorariaComPresenca,
        List<ItemInscricaoView> itens) {

    public record ItemInscricaoView(
            Long inscricaoId,
            Long atividadeId,
            String atividadeTitulo,
            TipoAtividade tipo,
            String ministrante,
            LocalDateTime inicio,
            LocalDateTime fim,
            int cargaHoraria,
            LocalDateTime dataInscricao,
            boolean presente,
            boolean podeCancelar) {
    }
}

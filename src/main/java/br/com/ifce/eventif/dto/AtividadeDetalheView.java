package br.com.ifce.eventif.dto;

import java.time.LocalDateTime;

import br.com.ifce.eventif.entity.TipoAtividade;

public record AtividadeDetalheView(
        Long id,
        String titulo,
        TipoAtividade tipo,
        String ministrante,
        LocalDateTime inicio,
        LocalDateTime fim,
        int cargaHoraria,
        int vagasTotais,
        long inscritos,
        long vagasRestantes,
        boolean inscrito,
        Long inscricaoId) {
}

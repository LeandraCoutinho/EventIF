package br.com.ifce.eventif.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import br.com.ifce.eventif.entity.TipoAtividade;

public record CertificadoView(
        Long eventoId,
        String participanteNome,
        String participanteEmail,
        String eventoTitulo,
        String eventoLocal,
        String categoriaNome,
        String organizadorNome,
        LocalDate dataInicio,
        LocalDate dataFim,
        int cargaHorariaTotal,
        LocalDate dataEmissao,
        String codigoVerificacao,
        List<AtividadeCertificadaView> atividades) {

    public record AtividadeCertificadaView(
            String titulo,
            TipoAtividade tipo,
            String ministrante,
            LocalDateTime inicio,
            int cargaHoraria) {
    }
}

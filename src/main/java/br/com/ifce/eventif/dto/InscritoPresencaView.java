package br.com.ifce.eventif.dto;

import java.time.LocalDateTime;

public record InscritoPresencaView(
        Long inscricaoId,
        String nomeParticipante,
        String emailParticipante,
        LocalDateTime dataInscricao,
        boolean presente) {
}

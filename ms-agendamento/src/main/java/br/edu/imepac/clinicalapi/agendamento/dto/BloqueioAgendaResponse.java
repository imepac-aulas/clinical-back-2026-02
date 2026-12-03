package br.edu.imepac.clinicalapi.agendamento.dto;

import java.time.LocalDateTime;

public record BloqueioAgendaResponse(
        Long id,
        LocalDateTime inicio,
        LocalDateTime fim,
        String motivo) {
}

package br.edu.imepac.clinicalapi.agendamento.dto;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import java.time.LocalDateTime;

public record HistoricoAgendamentoResponse(
        Long id,
        Long responsavelId,
        LocalDateTime dataHora,
        StatusAgendamento statusAnterior,
        StatusAgendamento statusNovo,
        String motivo) {
}

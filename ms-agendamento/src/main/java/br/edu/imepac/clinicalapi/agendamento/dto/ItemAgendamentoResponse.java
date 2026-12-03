package br.edu.imepac.clinicalapi.agendamento.dto;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import java.time.LocalDateTime;

public record ItemAgendamentoResponse(
        Long id,
        Long medicoId,
        Long procedimentoId,
        LocalDateTime inicio,
        LocalDateTime fim,
        Long salaId,
        StatusItemAgendamento status,
        ComposicaoPrecoResponse composicaoPreco) {
}

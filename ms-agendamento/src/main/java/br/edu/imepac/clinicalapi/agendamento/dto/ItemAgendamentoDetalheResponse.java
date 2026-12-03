package br.edu.imepac.clinicalapi.agendamento.dto;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import java.time.LocalDateTime;

public record ItemAgendamentoDetalheResponse(
        Long id,
        Long agendamentoId,
        StatusAgendamento statusAgendamento,
        Long pacienteId,
        Long atendenteId,
        Long convenioId,
        String numeroCarteirinha,
        Long medicoId,
        Long procedimentoId,
        LocalDateTime inicio,
        LocalDateTime fim,
        Long salaId,
        StatusItemAgendamento status,
        ComposicaoPrecoResponse composicaoPreco) {
}

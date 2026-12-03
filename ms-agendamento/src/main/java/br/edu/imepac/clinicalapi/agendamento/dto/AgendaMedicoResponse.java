package br.edu.imepac.clinicalapi.agendamento.dto;

import java.util.List;

public record AgendaMedicoResponse(
        Long id,
        Long medicoId,
        Boolean ativo,
        List<BloqueioAgendaResponse> bloqueios) {
}

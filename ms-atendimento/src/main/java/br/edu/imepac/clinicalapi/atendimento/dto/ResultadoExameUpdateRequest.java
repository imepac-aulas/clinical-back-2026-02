package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusResultadoExame;

public record ResultadoExameUpdateRequest(
        String laudo,
        StatusResultadoExame status
) {
}

package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusResultadoExame;

/** Atualiza laudo/status. Para publicar use PATCH /resultados-exame/{id}/publicar. */
public record ResultadoExameUpdateRequest(
        String laudo,
        StatusResultadoExame status
) {
}

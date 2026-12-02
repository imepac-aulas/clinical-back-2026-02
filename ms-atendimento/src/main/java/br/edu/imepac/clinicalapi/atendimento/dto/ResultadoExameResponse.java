package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusResultadoExame;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ResultadoExameResponse(
        UUID id,
        UUID atendimentoId,
        Long responsavelId,
        LocalDateTime publicadoEm,
        String laudo,
        StatusResultadoExame status,
        List<AnexoClinicoResponse> anexos
) {
}

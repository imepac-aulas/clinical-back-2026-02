package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusResultadoExame;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ResultadoExameRequest(
        @NotNull(message = "responsavelId é obrigatório") Long responsavelId,
        String laudo,
        StatusResultadoExame status,
        List<@Valid AnexoClinicoRequest> anexos
) {
}

package br.edu.imepac.clinicalapi.agendamento.dto;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MudancaStatusRequest(
        @NotNull(message = "novoStatus é obrigatório") StatusAgendamento novoStatus,
        @NotNull(message = "responsavelId é obrigatório") Long responsavelId,
        @Size(max = 400, message = "motivo deve ter no máximo 400 caracteres") String motivo) {
}

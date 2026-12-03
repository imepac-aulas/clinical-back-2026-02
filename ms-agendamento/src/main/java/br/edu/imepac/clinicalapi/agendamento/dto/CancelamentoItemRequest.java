package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CancelamentoItemRequest(
        @NotNull(message = "responsavelId é obrigatório") Long responsavelId,
        @NotBlank(message = "motivo é obrigatório para cancelar")
        @Size(max = 400, message = "motivo deve ter no máximo 400 caracteres") String motivo) {
}

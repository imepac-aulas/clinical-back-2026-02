package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record ReagendamentoItemRequest(
        @NotNull(message = "responsavelId é obrigatório") Long responsavelId,
        @NotNull(message = "inicio é obrigatório") LocalDateTime inicio,
        @NotNull(message = "fim é obrigatório") LocalDateTime fim,
        @Size(max = 200, message = "motivo deve ter no máximo 200 caracteres") String motivo) {
}

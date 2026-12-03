package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record BloqueioAgendaRequest(
        @NotNull(message = "inicio é obrigatório") LocalDateTime inicio,
        @NotNull(message = "fim é obrigatório") LocalDateTime fim,
        @Size(max = 500, message = "motivo deve ter no máximo 500 caracteres") String motivo) {
}

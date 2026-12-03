package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.constraints.NotNull;

public record AgendaMedicoStatusRequest(
        @NotNull(message = "ativo é obrigatório") Boolean ativo) {
}

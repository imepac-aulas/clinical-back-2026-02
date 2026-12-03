package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.constraints.NotNull;

public record AgendaMedicoRequest(
        @NotNull(message = "medicoId é obrigatório") Long medicoId,
        Boolean ativo) {
}

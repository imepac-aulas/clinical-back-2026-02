package br.edu.imepac.clinicalapi.atendimento.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ProntuarioRequest(
        @NotNull(message = "pacienteId é obrigatório") Long pacienteId,
        String alergias,
        String medicamentosEmUso,
        String doencasPreExistentes,
        String historicoFamiliar
) {
}

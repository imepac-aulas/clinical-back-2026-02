package br.edu.imepac.clinicalapi.atendimento.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RegistroClinicoRequest(
        @NotNull(message = "autorId é obrigatório") Long autorId,
        String queixaPrincipal,
        String anamnese,
        String exameFisico,
        String avaliacao,
        String conduta
) {
}

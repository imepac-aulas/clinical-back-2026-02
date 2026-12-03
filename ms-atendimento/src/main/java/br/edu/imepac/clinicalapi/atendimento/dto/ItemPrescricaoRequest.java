package br.edu.imepac.clinicalapi.atendimento.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ItemPrescricaoRequest(
        @NotBlank(message = "medicamento é obrigatório") @Size(max = 255) String medicamento,
        @NotBlank(message = "dosagem é obrigatória") @Size(max = 100) String dosagem,
        @NotBlank(message = "frequencia é obrigatória") @Size(max = 100) String frequencia,
        @Size(max = 100) String duracao,
        @Size(max = 50) String viaAdministracao
) {
}

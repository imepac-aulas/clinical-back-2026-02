package br.edu.imepac.clinicalapi.atendimento.dto;

import java.util.UUID;

public record ItemPrescricaoResponse(
        UUID id,
        String medicamento,
        String dosagem,
        String frequencia,
        String duracao,
        String viaAdministracao
) {
}

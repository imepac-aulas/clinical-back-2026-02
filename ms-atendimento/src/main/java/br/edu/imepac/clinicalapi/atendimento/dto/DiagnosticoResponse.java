package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.GravidadeDiagnostico;

import java.time.LocalDateTime;
import java.util.UUID;

public record DiagnosticoResponse(
        UUID id,
        UUID atendimentoId,
        Long pacienteId,
        Long medicoId,
        LocalDateTime dataDiagnostico,
        String cid10,
        String descricao,
        GravidadeDiagnostico gravidade
) {
}

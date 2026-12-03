package br.edu.imepac.clinicalapi.atendimento.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ProntuarioResponse(
        UUID id,
        Long pacienteId,
        LocalDateTime criadoEm,
        String alergias,
        String medicamentosEmUso,
        String doencasPreExistentes,
        String historicoFamiliar
) {
}

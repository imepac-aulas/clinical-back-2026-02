package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

import java.util.List;
import java.util.UUID;

/** Contrato MedicoResumo publicado pelo MS Administrativo. */
public record MedicoResumoDTO(
        Long id,
        UUID uuid,
        String nome,
        String crm,
        String ufCrm,
        List<EspecialidadeResumoDTO> especialidades,
        Boolean ativo
) {
    public record EspecialidadeResumoDTO(Long id, UUID uuid, String nome, Boolean ativo) {}
}

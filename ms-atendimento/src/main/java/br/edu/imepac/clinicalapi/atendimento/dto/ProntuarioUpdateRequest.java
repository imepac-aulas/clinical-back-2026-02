package br.edu.imepac.clinicalapi.atendimento.dto;

/** Atualização do prontuário. O paciente não pode ser alterado. */
public record ProntuarioUpdateRequest(
        String alergias,
        String medicamentosEmUso,
        String doencasPreExistentes,
        String historicoFamiliar
) {
}

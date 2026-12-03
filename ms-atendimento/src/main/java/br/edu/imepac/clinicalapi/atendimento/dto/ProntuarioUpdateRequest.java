package br.edu.imepac.clinicalapi.atendimento.dto;

public record ProntuarioUpdateRequest(
        String alergias,
        String medicamentosEmUso,
        String doencasPreExistentes,
        String historicoFamiliar
) {
}

package br.edu.imepac.clinicalapi.atendimento.dto;

import java.util.UUID;

public record ItemSolicitacaoExameResponse(
        UUID id,
        Long procedimentoId,
        String descricaoExame
) {
}

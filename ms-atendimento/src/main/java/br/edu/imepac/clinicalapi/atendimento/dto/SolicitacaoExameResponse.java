package br.edu.imepac.clinicalapi.atendimento.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record SolicitacaoExameResponse(
        UUID id,
        UUID atendimentoId,
        UUID diagnosticoId,
        LocalDateTime solicitadaEm,
        String indicacaoClinica,
        List<ItemSolicitacaoExameResponse> itens
) {
}

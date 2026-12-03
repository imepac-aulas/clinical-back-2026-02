package br.edu.imepac.clinicalapi.atendimento.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record PrescricaoResponse(
        UUID id,
        UUID atendimentoId,
        LocalDateTime emitidaEm,
        String orientacoes,
        List<ItemPrescricaoResponse> itens
) {
}

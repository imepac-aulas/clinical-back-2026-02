package br.edu.imepac.clinicalapi.atendimento.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ConsumoInsumoResponse(
        UUID id,
        UUID atendimentoId,
        Long insumoId,
        Long responsavelId,
        BigDecimal quantidade,
        LocalDateTime registradoEm,
        String justificativa
) {
}

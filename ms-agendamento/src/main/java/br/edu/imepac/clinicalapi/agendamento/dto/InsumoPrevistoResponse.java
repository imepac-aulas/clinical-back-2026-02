package br.edu.imepac.clinicalapi.agendamento.dto;

import java.math.BigDecimal;

public record InsumoPrevistoResponse(
        Long id,
        Long insumoId,
        String unidadeMedida,
        BigDecimal quantidade,
        BigDecimal custoUnitario) {
}

package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;

public record ComposicaoPrecoRequest(
        Long custoMedicoVigenteId,
        Long politicaPrecoId,
        Long coberturaProcedimentoId,
        @NotNull(message = "custoMedico é obrigatório")
        @PositiveOrZero(message = "custoMedico não pode ser negativo") BigDecimal custoMedico,
        @PositiveOrZero(message = "percentualAcrescimoMedico não pode ser negativo") BigDecimal percentualAcrescimoMedico,
        @PositiveOrZero(message = "percentualAcrescimoInsumos não pode ser negativo") BigDecimal percentualAcrescimoInsumos,
        @PositiveOrZero(message = "percentualCobertura não pode ser negativo")
        @DecimalMax(value = "100", message = "percentualCobertura deve ser no máximo 100") BigDecimal percentualCobertura,
        @Valid List<InsumoPrevistoRequest> insumos) {
}

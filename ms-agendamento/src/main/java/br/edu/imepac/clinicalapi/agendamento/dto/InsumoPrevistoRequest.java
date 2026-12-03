package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record InsumoPrevistoRequest(
        @NotNull(message = "insumoId é obrigatório") Long insumoId,
        @Size(max = 30, message = "unidadeMedida deve ter no máximo 30 caracteres") String unidadeMedida,
        @NotNull(message = "quantidade é obrigatória")
        @DecimalMin(value = "0.001", message = "quantidade deve ser maior que zero") BigDecimal quantidade,
        @NotNull(message = "custoUnitario é obrigatório")
        @PositiveOrZero(message = "custoUnitario não pode ser negativo") BigDecimal custoUnitario) {
}

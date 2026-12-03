package br.edu.imepac.clinicalapi.atendimento.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record ConsumoInsumoRequest(
        @NotNull(message = "insumoId é obrigatório") Long insumoId,
        @NotNull(message = "responsavelId é obrigatório") Long responsavelId,
        @NotNull(message = "quantidade é obrigatória")
        @Positive(message = "quantidade deve ser maior que zero")
        @Digits(integer = 9, fraction = 3, message = "quantidade aceita até 9 inteiros e 3 casas decimais")
        BigDecimal quantidade,
        String justificativa,
        UUID reservaEstoqueId
) {
}

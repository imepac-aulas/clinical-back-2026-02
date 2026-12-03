package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ItemKitQuantidadeRequest(
        @NotNull(message = "A quantidade é obrigatória")
        @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade deve ser maior que zero")
        @Digits(integer = 10, fraction = 0, message = "Informe quantidade inteira")
        @jakarta.validation.constraints.DecimalMax("2147483647")
        BigDecimal quantidade) {
}

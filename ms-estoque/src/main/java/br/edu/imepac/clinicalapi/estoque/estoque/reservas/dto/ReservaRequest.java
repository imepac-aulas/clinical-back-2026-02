package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Solicitação de reserva (contrato do guia, enviada pelo microsserviço de agendamento).
 * {@code confirmarAutomaticamente} é opcional (padrão true): se false, a reserva fica PENDENTE
 * (já bloqueando o saldo) até a chamada de /confirmar.
 */
public record ReservaRequest(
        @NotNull(message = "O agendamentoId é obrigatório")
        UUID agendamentoId,

        @NotNull(message = "O solicitanteId é obrigatório")
        UUID solicitanteId,

        @NotNull(message = "O kitProcedimentoId é obrigatório")
        UUID kitProcedimentoId,

        @NotNull(message = "A quantidade é obrigatória")
        @Min(value = 1, message = "A quantidade deve ser no mínimo 1")
        Integer quantidade,

        Boolean confirmarAutomaticamente) {
}

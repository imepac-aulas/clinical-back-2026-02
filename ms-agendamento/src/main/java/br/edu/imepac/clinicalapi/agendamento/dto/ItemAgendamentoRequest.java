package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record ItemAgendamentoRequest(
        @NotNull(message = "medicoId é obrigatório") Long medicoId,
        @NotNull(message = "procedimentoId é obrigatório") Long procedimentoId,
        @NotNull(message = "inicio é obrigatório") LocalDateTime inicio,
        @NotNull(message = "fim é obrigatório") LocalDateTime fim,
        @Valid ComposicaoPrecoRequest composicaoPreco) {
}

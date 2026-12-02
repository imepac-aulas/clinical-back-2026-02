package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.TipoAtendimento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDateTime;
import java.util.UUID;

public record AtendimentoRequest(
        @NotNull(message = "prontuarioId é obrigatório") UUID prontuarioId,
        Long itemAgendamentoId,
        @NotNull(message = "medicoId é obrigatório") Long medicoId,
        Long procedimentoId,
        @NotNull(message = "tipo é obrigatório") TipoAtendimento tipo,
        @PastOrPresent(message = "inicio não pode estar no futuro") LocalDateTime inicio,
        String queixaPrincipal,
        String observacoes
) {
}

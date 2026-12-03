package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AgendamentoRequest(
        @NotNull(message = "pacienteId é obrigatório") Long pacienteId,
        @NotNull(message = "atendenteId é obrigatório") Long atendenteId,
        Long convenioId,
        @Size(max = 100, message = "numeroCarteirinha deve ter no máximo 100 caracteres") String numeroCarteirinha,
        @Size(max = 1000, message = "observacoes deve ter no máximo 1000 caracteres") String observacoes,
        @NotEmpty(message = "Informe ao menos um item de agendamento") @Valid List<ItemAgendamentoRequest> itens) {
}

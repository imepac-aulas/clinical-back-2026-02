package br.edu.imepac.clinicalapi.agendamento.dto;

import jakarta.validation.constraints.Size;

public record AgendamentoAtualizacaoRequest(
        Long convenioId,
        @Size(max = 100, message = "numeroCarteirinha deve ter no máximo 100 caracteres") String numeroCarteirinha,
        @Size(max = 1000, message = "observacoes deve ter no máximo 1000 caracteres") String observacoes) {
}

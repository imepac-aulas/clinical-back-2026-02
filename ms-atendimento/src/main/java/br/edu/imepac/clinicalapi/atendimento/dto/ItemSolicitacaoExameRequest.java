package br.edu.imepac.clinicalapi.atendimento.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ItemSolicitacaoExameRequest(
        @NotNull(message = "procedimentoId é obrigatório") Long procedimentoId,
        @Size(max = 255) String descricaoExame
) {
}

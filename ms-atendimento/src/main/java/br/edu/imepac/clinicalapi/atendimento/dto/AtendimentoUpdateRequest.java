package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.TipoAtendimento;

import java.util.UUID;

/** Campos editáveis enquanto o atendimento está em andamento (null = não altera). */
public record AtendimentoUpdateRequest(
        Long procedimentoId,
        TipoAtendimento tipo,
        String queixaPrincipal,
        String observacoes
) {
}

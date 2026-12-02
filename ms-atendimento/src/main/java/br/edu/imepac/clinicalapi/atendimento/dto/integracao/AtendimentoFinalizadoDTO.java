package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

import java.time.LocalDateTime;
import java.util.UUID;

/** Dados enviados ao financeiro quando um atendimento é finalizado. */
public record AtendimentoFinalizadoDTO(
        UUID atendimentoId,
        Long itemAgendamentoId,
        Long pacienteId,
        Long medicoId,
        Long procedimentoId,
        LocalDateTime inicio,
        LocalDateTime fim
) {
}

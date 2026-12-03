package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

import java.time.LocalDateTime;
import java.util.UUID;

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

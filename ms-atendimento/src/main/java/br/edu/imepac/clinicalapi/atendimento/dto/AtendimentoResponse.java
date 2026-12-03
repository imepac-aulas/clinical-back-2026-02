package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusAtendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.TipoAtendimento;

import java.time.LocalDateTime;
import java.util.UUID;

public record AtendimentoResponse(
        UUID id,
        UUID prontuarioId,
        Long pacienteId,
        Long itemAgendamentoId,
        Long medicoId,
        Long procedimentoId,
        TipoAtendimento tipo,
        LocalDateTime inicio,
        LocalDateTime fim,
        StatusAtendimento status,
        String queixaPrincipal,
        String observacoes
) {
}

package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

public record ItemAgendamentoResumoDTO(
        Long id,
        Long agendamentoId,
        String statusAgendamento,
        Long pacienteId,
        Long medicoId,
        Long procedimentoId,
        String status
) {
}

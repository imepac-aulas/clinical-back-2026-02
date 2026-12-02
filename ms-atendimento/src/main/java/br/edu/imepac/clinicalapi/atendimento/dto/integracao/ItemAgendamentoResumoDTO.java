package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

/**
 * Parte do ItemAgendamentoDetalheResponse do MS Agendamento (GET /api/agendamentos/itens/{itemId}).
 * Campos que o Atendimento não usa são ignorados.
 */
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

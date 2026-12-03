package br.edu.imepac.clinicalapi.agendamento.dto;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AgendamentoResponse(
        Long id,
        Long pacienteId,
        Long atendenteId,
        Long convenioId,
        String numeroCarteirinha,
        LocalDateTime criadoEm,
        StatusAgendamento status,
        String observacoes,
        BigDecimal valorTotal,
        BigDecimal valorPaciente,
        BigDecimal valorConvenio,
        List<ItemAgendamentoResponse> itens,
        List<HistoricoAgendamentoResponse> historico) {
}

package br.edu.imepac.clinicalapi.agendamento.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ComposicaoPrecoResponse(
        Long id,
        LocalDateTime calculadoEm,
        Long custoMedicoVigenteId,
        Long politicaPrecoId,
        Long coberturaProcedimentoId,
        BigDecimal custoMedico,
        BigDecimal percentualAcrescimoMedico,
        BigDecimal percentualAcrescimoInsumos,
        BigDecimal percentualCobertura,
        BigDecimal valorTotal,
        BigDecimal valorPaciente,
        BigDecimal valorConvenio,
        List<InsumoPrevistoResponse> insumosPrevistos) {
}

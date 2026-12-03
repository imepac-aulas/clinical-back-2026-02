package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FaturamentoAtendimentoDTO(
        UUID atendimentoId,
        Long pacienteId,
        Long medicoId,
        String categoria,
        String descricao,
        BigDecimal valor,
        LocalDate dataCompetencia,
        LocalDate vencimento,
        List<Item> itens
) {
    public record Item(Long insumoId, String descricao, BigDecimal quantidade, BigDecimal custoUnitario) {
    }
}

package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

import java.math.BigDecimal;

public record ProcedimentoResumoDTO(Long id, String tipo, String nome, BigDecimal valorBase) {
}

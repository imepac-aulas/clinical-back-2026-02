package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

import java.math.BigDecimal;

public record InsumoResumoDTO(Long id, String nome, BigDecimal custoUnitario) {
}

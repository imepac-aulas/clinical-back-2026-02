package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemIndisponivel(UUID produtoId, BigDecimal quantidadeNecessaria, BigDecimal saldoDisponivel) {
}

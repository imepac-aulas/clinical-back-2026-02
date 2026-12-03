package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemDisponibilidade(UUID produtoId, BigDecimal quantidadeNecessaria,
                                  BigDecimal saldoDisponivel, Boolean disponivel) {
}

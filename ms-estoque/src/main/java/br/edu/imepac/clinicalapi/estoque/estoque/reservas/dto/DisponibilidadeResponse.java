package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import java.util.List;
import java.util.UUID;

/** saldo disponível = saldo físico (lotes aptos) menos reservas ativas. */
public record DisponibilidadeResponse(
        UUID produtoId,
        UUID kitProcedimentoId,
        Integer quantidade,
        Boolean disponivel,
        List<ItemDisponibilidade> itens) {
}

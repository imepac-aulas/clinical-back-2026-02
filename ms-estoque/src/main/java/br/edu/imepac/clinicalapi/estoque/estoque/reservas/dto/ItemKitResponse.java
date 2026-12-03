package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemKit;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemKitResponse(UUID id, UUID kitProcedimentoId, UUID produtoId, BigDecimal quantidade) {

    public static ItemKitResponse from(ItemKit item) {
        return new ItemKitResponse(item.getId(), item.getKitProcedimento().getId(),
                item.getProdutoId(), item.getQuantidade());
    }
}

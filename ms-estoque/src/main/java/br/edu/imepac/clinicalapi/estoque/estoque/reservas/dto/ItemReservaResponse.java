package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemReserva;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ItemReservaResponse(UUID id, UUID produtoId, BigDecimal quantidade, List<AlocacaoResponse> alocacoes) {

    public static ItemReservaResponse from(ItemReserva item) {
        return new ItemReservaResponse(item.getId(), item.getProdutoId(), item.getQuantidade(),
                item.getAlocacoes().stream().map(AlocacaoResponse::from).toList());
    }
}

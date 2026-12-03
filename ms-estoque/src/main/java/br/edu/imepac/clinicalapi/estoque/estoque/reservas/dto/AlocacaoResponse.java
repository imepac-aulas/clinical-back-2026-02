package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.AlocacaoReservaLote;

import java.math.BigDecimal;
import java.util.UUID;

public record AlocacaoResponse(UUID id, UUID loteEstoqueId, BigDecimal quantidadeAlocada) {

    public static AlocacaoResponse from(AlocacaoReservaLote a) {
        return new AlocacaoResponse(a.getId(), a.getLoteEstoqueId(), a.getQuantidadeAlocada());
    }
}

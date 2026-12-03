package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.KitProcedimento;

import java.util.UUID;

public record KitResponse(UUID id, String nome, String descricao, Boolean ativo) {

    public static KitResponse from(KitProcedimento kit) {
        return new KitResponse(kit.getId(), kit.getNome(), kit.getDescricao(), kit.getAtivo());
    }
}

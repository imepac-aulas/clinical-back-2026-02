package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

import java.math.BigDecimal;

// GET /insumos/{id}. o cadastro de insumos fica no ms-administrativo (o ms-estoque também escreve lá)
public record InsumoAdm(
        Long id,
        String codigo,
        String nome,
        String unidadeMedida,
        BigDecimal custoUnitario,
        Boolean ativo) {
}

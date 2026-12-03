package br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration;

import java.util.UUID;

/**
 * CONTRATO com o módulo 1 (Pessoa 1 - Cadastros e compras).
 * A Pessoa 1 implementa esta interface como um @Service/@Component Spring (injeção de dependência,
 * sem HTTP, pois é o mesmo projeto). Enquanto isso, o perfil "mock" fornece uma implementação em memória.
 */
public interface ProdutoGateway {

    /** @return true se o produto existe e está ativo. */
    boolean existeEAtivo(UUID produtoId);
}

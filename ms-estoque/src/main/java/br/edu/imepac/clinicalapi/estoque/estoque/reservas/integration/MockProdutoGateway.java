package br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Implementação de teste (perfil "mock"): considera qualquer produto existente e ativo. */
@Component
@Profile("mock")
public class MockProdutoGateway implements ProdutoGateway {

    @Override
    public boolean existeEAtivo(UUID produtoId) {
        return produtoId != null;
    }
}

package br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.EstoqueIndisponivelException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Implementação EM MEMÓRIA do módulo 2 (perfil "mock"), só para testar kits/reservas no Swagger
 * antes da integração real. Cada produto tem um único lote fictício com saldo físico inicial
 * igual a {@code estoque.mock.saldo-padrao}. Os dados somem ao reiniciar a aplicação.
 */
@Component
@Profile("mock")
public class MockEstoqueGateway implements EstoqueGateway {

    private final BigDecimal saldoPadrao;
    private final Map<UUID, BigDecimal> fisico = new HashMap<>();
    private final Map<UUID, BigDecimal> reservado = new HashMap<>();
    private final Map<UUID, UUID> loteParaProduto = new HashMap<>();

    public MockEstoqueGateway(@Value("${estoque.mock.saldo-padrao:100}") BigDecimal saldoPadrao) {
        this.saldoPadrao = saldoPadrao;
    }

    private UUID loteDoProduto(UUID produtoId) {
        UUID lote = UUID.nameUUIDFromBytes(("lote-mock-" + produtoId).getBytes(StandardCharsets.UTF_8));
        loteParaProduto.putIfAbsent(lote, produtoId);
        fisico.putIfAbsent(produtoId, saldoPadrao);
        reservado.putIfAbsent(produtoId, BigDecimal.ZERO);
        return lote;
    }

    @Override
    public synchronized BigDecimal consultarSaldoDisponivel(UUID produtoId) {
        loteDoProduto(produtoId);
        return fisico.get(produtoId).subtract(reservado.get(produtoId));
    }

    @Override
    public synchronized List<AlocacaoLote> bloquearPorLote(UUID produtoId, BigDecimal quantidade) {
        UUID lote = loteDoProduto(produtoId);
        BigDecimal disponivel = fisico.get(produtoId).subtract(reservado.get(produtoId));
        if (disponivel.compareTo(quantidade) < 0) {
            throw new EstoqueIndisponivelException("Saldo insuficiente (mock) para o produto " + produtoId);
        }
        reservado.put(produtoId, reservado.get(produtoId).add(quantidade));
        return List.of(new AlocacaoLote(lote, quantidade));
    }

    @Override
    public synchronized void liberarBloqueio(UUID loteEstoqueId, BigDecimal quantidade) {
        UUID produtoId = loteParaProduto.get(loteEstoqueId);
        if (produtoId == null) {
            throw new IllegalStateException("Lote desconhecido (mock): " + loteEstoqueId);
        }
        reservado.put(produtoId, reservado.get(produtoId).subtract(quantidade).max(BigDecimal.ZERO));
    }

    @Override
    public synchronized void baixarBloqueado(UUID loteEstoqueId, BigDecimal quantidade,
                                             UUID reservaId, UUID responsavelId) {
        UUID produtoId = loteParaProduto.get(loteEstoqueId);
        if (produtoId == null) {
            throw new IllegalStateException("Lote desconhecido (mock): " + loteEstoqueId);
        }
        if (reservado.get(produtoId).compareTo(quantidade) < 0 || fisico.get(produtoId).compareTo(quantidade) < 0) {
            throw new IllegalStateException("Baixa maior que o saldo bloqueado (mock)");
        }
        fisico.put(produtoId, fisico.get(produtoId).subtract(quantidade));
        reservado.put(produtoId, reservado.get(produtoId).subtract(quantidade));
    }
}

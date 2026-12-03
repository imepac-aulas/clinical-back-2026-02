package br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.EstoqueIndisponivelException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * CONTRATO com o módulo 2 (Pessoa 2 - Controle de estoque).
 * A Pessoa 2 implementa esta interface como um @Service/@Component Spring. Regras esperadas:
 * <ul>
 *   <li>Todas as alterações de saldo passam pelo módulo 2, que impede saldo negativo.</li>
 *   <li>Só consideram-se lotes aptos (não vencidos); preferência por quem vence primeiro (FEFO).</li>
 *   <li>Saldo disponível = saldo físico menos quantidade bloqueada por reservas ativas.</li>
 *   <li>Os métodos de escrita devem ser transacionais e proteger a concorrência
 *       (ex.: lock pessimista nos lotes), para que duas reservas nunca bloqueiem o mesmo saldo.</li>
 * </ul>
 */
public interface EstoqueGateway {

    /** Saldo disponível (físico apto menos reservado) de um produto, somando todos os lotes aptos. */
    BigDecimal consultarSaldoDisponivel(UUID produtoId);

    /**
     * Bloqueia (reserva) a quantidade, distribuindo por lotes (menor validade primeiro).
     * NÃO reduz o saldo físico. A operação é atômica: ou bloqueia tudo, ou lança
     * {@link EstoqueIndisponivelException} sem bloquear nada.
     *
     * @return lotes e quantidades bloqueadas; a soma deve ser igual à quantidade pedida.
     */
    List<AlocacaoLote> bloquearPorLote(UUID produtoId, BigDecimal quantidade);

    /** Libera um bloqueio feito anteriormente (cancelamento, expiração ou compensação de falha). */
    void liberarBloqueio(UUID loteEstoqueId, BigDecimal quantidade);

    /**
     * Dá a baixa física da quantidade bloqueada no lote (consumo): reduz o saldo físico,
     * remove o bloqueio e registra a MovimentacaoEstoque (origem CONSUMO, origemId = reservaId).
     */
    void baixarBloqueado(UUID loteEstoqueId, BigDecimal quantidade, UUID reservaId, UUID responsavelId);

    /** Quantidade bloqueada em um lote. */
    record AlocacaoLote(UUID loteEstoqueId, BigDecimal quantidade) {
    }
}

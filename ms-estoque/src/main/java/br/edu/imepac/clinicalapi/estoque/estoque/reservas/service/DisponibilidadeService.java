package br.edu.imepac.clinicalapi.estoque.estoque.reservas.service;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.DisponibilidadeResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemDisponibilidade;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemKit;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RegraNegocioException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RequisicaoInvalidaException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration.EstoqueGateway;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.ItemKitRepository;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.KitProcedimentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Consulta de disponibilidade: saldo disponível = saldo físico apto menos reservas ativas (via módulo 2). */
@Service
@RequiredArgsConstructor
public class DisponibilidadeService {

    private final KitProcedimentoRepository kitRepository;
    private final ItemKitRepository itemKitRepository;
    private final EstoqueGateway estoqueGateway;

    /**
     * Informe exatamente um entre produtoId e kitProcedimentoId.
     * Para kit, a quantidade multiplica os itens do kit. Quantidade padrão: 1.
     */
    @Transactional(readOnly = true)
    public DisponibilidadeResponse consultar(UUID produtoId, UUID kitProcedimentoId, Integer quantidade) {
        if ((produtoId == null) == (kitProcedimentoId == null)) {
            throw new RequisicaoInvalidaException("Informe exatamente um parâmetro: produtoId ou kitProcedimentoId");
        }
        int qtd = quantidade == null ? 1 : quantidade;
        if (qtd < 1) {
            throw new RequisicaoInvalidaException("A quantidade deve ser no mínimo 1");
        }

        Map<UUID, BigDecimal> necessidades = new LinkedHashMap<>();
        if (produtoId != null) {
            necessidades.put(produtoId, BigDecimal.valueOf(qtd));
        } else {
            necessidades.putAll(necessidadesDoKit(kitProcedimentoId, qtd));
        }

        List<ItemDisponibilidade> itens = new ArrayList<>();
        boolean tudoDisponivel = true;
        for (Map.Entry<UUID, BigDecimal> e : necessidades.entrySet()) {
            BigDecimal saldo = estoqueGateway.consultarSaldoDisponivel(e.getKey());
            boolean ok = saldo.compareTo(e.getValue()) >= 0;
            tudoDisponivel &= ok;
            itens.add(new ItemDisponibilidade(e.getKey(), e.getValue(), saldo, ok));
        }
        return new DisponibilidadeResponse(produtoId, kitProcedimentoId, qtd, tudoDisponivel, itens);
    }

    private Map<UUID, BigDecimal> necessidadesDoKit(UUID kitId, int qtd) {
        var kit = kitRepository.findById(kitId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Kit de procedimento não encontrado: " + kitId));
        if (!Boolean.TRUE.equals(kit.getAtivo())) throw new RegraNegocioException("Kit desativado");
        List<ItemKit> itensKit = itemKitRepository.findByKitProcedimentoId(kitId);
        if (itensKit.isEmpty()) {
            throw new RegraNegocioException("O kit não possui itens");
        }
        BigDecimal multiplicador = BigDecimal.valueOf(qtd);
        Map<UUID, BigDecimal> necessidades = new LinkedHashMap<>();
        for (ItemKit item : itensKit) {
            necessidades.merge(item.getProdutoId(), item.getQuantidade().multiply(multiplicador), BigDecimal::add);
        }
        return necessidades;
    }
}

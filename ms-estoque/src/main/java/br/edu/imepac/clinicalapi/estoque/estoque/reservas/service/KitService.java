package br.edu.imepac.clinicalapi.estoque.estoque.reservas.service;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemKitQuantidadeRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemKitRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemKitResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.KitRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.KitResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemKit;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.KitProcedimento;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.ConflitoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RegraNegocioException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration.ProdutoGateway;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.ItemKitRepository;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.KitProcedimentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class KitService {

    private final KitProcedimentoRepository kitRepository;
    private final ItemKitRepository itemKitRepository;
    private final ProdutoGateway produtoGateway;

    @Transactional
    public KitResponse criar(KitRequest request) {
        KitProcedimento kit = new KitProcedimento();
        aplicar(kit, request);
        kit.setAtivo(true);
        return KitResponse.from(kitRepository.save(kit));
    }

    @Transactional(readOnly = true)
    public List<KitResponse> listar(Boolean ativo) {
        List<KitProcedimento> kits = ativo == null
                ? kitRepository.findAllByOrderByNomeAsc()
                : kitRepository.findByAtivoOrderByNomeAsc(ativo);
        return kits.stream().map(KitResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public KitResponse buscar(UUID id) {
        return KitResponse.from(buscarEntidade(id));
    }

    @Transactional
    public KitResponse atualizar(UUID id, KitRequest request) {
        KitProcedimento kit = buscarEntidade(id);
        aplicar(kit, request);
        return KitResponse.from(kitRepository.save(kit));
    }

    /** Desativa o kit (exclusão lógica). Reservas já criadas não são afetadas. */
    @Transactional
    public void desativar(UUID id) {
        KitProcedimento kit = buscarEntidade(id);
        kit.setAtivo(false);
        kitRepository.save(kit);
    }

    // ---------------- itens do kit ----------------

    @Transactional
    public ItemKitResponse adicionarItem(UUID kitId, ItemKitRequest request) {
        KitProcedimento kit = buscarEntidade(kitId);
        if (!Boolean.TRUE.equals(kit.getAtivo())) {
            throw new ConflitoException("Não é possível alterar um kit desativado");
        }
        if (!produtoGateway.existeEAtivo(request.produtoId())) {
            throw new RegraNegocioException("Produto não encontrado ou inativo: " + request.produtoId());
        }
        if (itemKitRepository.existsByKitProcedimentoIdAndProdutoId(kitId, request.produtoId())) {
            throw new ConflitoException("O produto já faz parte do kit; atualize a quantidade do item existente");
        }
        ItemKit item = new ItemKit();
        item.setKitProcedimento(kit);
        item.setProdutoId(request.produtoId());
        try { if (request.quantidade().intValueExact() <= 0) throw new ArithmeticException(); } catch (ArithmeticException ex) { throw new RegraNegocioException("Quantidade deve ser inteira e positiva"); }
        item.setQuantidade(request.quantidade());
        return ItemKitResponse.from(itemKitRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<ItemKitResponse> listarItens(UUID kitId) {
        buscarEntidade(kitId);
        return itemKitRepository.findByKitProcedimentoId(kitId).stream().map(ItemKitResponse::from).toList();
    }

    @Transactional
    public ItemKitResponse atualizarItem(UUID kitId, UUID itemId, ItemKitQuantidadeRequest request) {
        KitProcedimento kit = buscarEntidade(kitId);
        if (!Boolean.TRUE.equals(kit.getAtivo())) {
            throw new ConflitoException("Não é possível alterar um kit desativado");
        }
        ItemKit item = buscarItem(kitId, itemId);
        try { if (request.quantidade().intValueExact() <= 0) throw new ArithmeticException(); } catch (ArithmeticException ex) { throw new RegraNegocioException("Quantidade deve ser inteira e positiva"); }
        item.setQuantidade(request.quantidade());
        return ItemKitResponse.from(itemKitRepository.save(item));
    }

    @Transactional
    public void removerItem(UUID kitId, UUID itemId) {
        KitProcedimento kit = buscarEntidade(kitId);
        if (!Boolean.TRUE.equals(kit.getAtivo())) {
            throw new ConflitoException("Não é possível alterar um kit desativado");
        }
        itemKitRepository.delete(buscarItem(kitId, itemId));
    }

    // ---------------- auxiliares ----------------

    private void aplicar(KitProcedimento kit, KitRequest request) {
        kit.setNome(request.nome().trim());
        kit.setDescricao(request.descricao() == null ? null : request.descricao().trim());
    }

    private KitProcedimento buscarEntidade(UUID id) {
        return kitRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Kit de procedimento não encontrado: " + id));
    }

    private ItemKit buscarItem(UUID kitId, UUID itemId) {
        return itemKitRepository.findByIdAndKitProcedimentoId(itemId, kitId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Item " + itemId + " não encontrado no kit " + kitId));
    }
}

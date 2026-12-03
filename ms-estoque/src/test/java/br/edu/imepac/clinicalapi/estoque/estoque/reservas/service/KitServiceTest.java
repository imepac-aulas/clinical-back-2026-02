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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class KitServiceTest {

    @Mock
    private KitProcedimentoRepository kitRepository;
    @Mock
    private ItemKitRepository itemKitRepository;
    @Mock
    private ProdutoGateway produtoGateway;

    private KitService service;

    private final UUID kitId = UUID.randomUUID();
    private final UUID seringaId = UUID.randomUUID();
    private KitProcedimento kit;

    @BeforeEach
    void setUp() {
        service = new KitService(kitRepository, itemKitRepository, produtoGateway);

        kit = new KitProcedimento();
        kit.setId(kitId);
        kit.setNome("Coleta de sangue");
        kit.setAtivo(true);

        when(kitRepository.findById(kitId)).thenReturn(Optional.of(kit));
        when(kitRepository.save(any(KitProcedimento.class))).thenAnswer(inv -> {
            KitProcedimento k = inv.getArgument(0);
            if (k.getId() == null) {
                k.setId(UUID.randomUUID());
            }
            return k;
        });
        when(itemKitRepository.save(any(ItemKit.class))).thenAnswer(inv -> {
            ItemKit i = inv.getArgument(0);
            if (i.getId() == null) {
                i.setId(UUID.randomUUID());
            }
            return i;
        });
        when(produtoGateway.existeEAtivo(seringaId)).thenReturn(true);
    }

    @Test
    void criaKitVazioAtivo() {
        KitResponse resposta = service.criar(new KitRequest("  Sutura ", "Kit de sutura"));

        assertEquals("Sutura", resposta.nome());
        assertEquals("Kit de sutura", resposta.descricao());
        assertTrue(resposta.ativo());
        assertEquals(UUID.class, resposta.id().getClass());
    }

    @Test
    void adicionaItemAoKit() {
        when(itemKitRepository.existsByKitProcedimentoIdAndProdutoId(kitId, seringaId)).thenReturn(false);

        ItemKitResponse resposta = service.adicionarItem(kitId, new ItemKitRequest(seringaId, new BigDecimal("2")));

        assertEquals(seringaId, resposta.produtoId());
        assertEquals(kitId, resposta.kitProcedimentoId());
        assertEquals(0, new BigDecimal("2").compareTo(resposta.quantidade()));
    }

    @Test
    void naoPermiteProdutoDuplicadoNoKit() {
        when(itemKitRepository.existsByKitProcedimentoIdAndProdutoId(kitId, seringaId)).thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> service.adicionarItem(kitId, new ItemKitRequest(seringaId, BigDecimal.ONE)));
        verify(itemKitRepository, never()).save(any());
    }

    @Test
    void naoPermiteProdutoInexistente() {
        UUID inexistente = UUID.randomUUID();
        when(produtoGateway.existeEAtivo(inexistente)).thenReturn(false);

        assertThrows(RegraNegocioException.class,
                () -> service.adicionarItem(kitId, new ItemKitRequest(inexistente, BigDecimal.ONE)));
        verify(itemKitRepository, never()).save(any());
    }

    @Test
    void naoAdicionaItemEmKitDesativado() {
        kit.setAtivo(false);

        assertThrows(ConflitoException.class,
                () -> service.adicionarItem(kitId, new ItemKitRequest(seringaId, BigDecimal.ONE)));
    }

    @Test
    void kitInexistenteLancaNaoEncontrado() {
        UUID outro = UUID.randomUUID();
        when(kitRepository.findById(outro)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar(outro));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.listarItens(outro));
    }

    @Test
    void desativaKitSemExcluir() {
        service.desativar(kitId);

        assertFalse(kit.getAtivo());
        verify(kitRepository).save(kit);
        verify(kitRepository, never()).delete(any());
    }

    @Test
    void atualizaQuantidadeDoItem() {
        ItemKit item = new ItemKit();
        item.setId(UUID.randomUUID());
        item.setKitProcedimento(kit);
        item.setProdutoId(seringaId);
        item.setQuantidade(BigDecimal.ONE);
        when(itemKitRepository.findByIdAndKitProcedimentoId(item.getId(), kitId)).thenReturn(Optional.of(item));

        ItemKitResponse resposta = service.atualizarItem(kitId, item.getId(),
                new ItemKitQuantidadeRequest(new BigDecimal("5")));

        assertEquals(0, new BigDecimal("5").compareTo(resposta.quantidade()));
    }

    @Test
    void listaItensDoKit() {
        ItemKit item = new ItemKit();
        item.setId(UUID.randomUUID());
        item.setKitProcedimento(kit);
        item.setProdutoId(seringaId);
        item.setQuantidade(BigDecimal.ONE);
        when(itemKitRepository.findByKitProcedimentoId(kitId)).thenReturn(List.of(item));

        assertEquals(1, service.listarItens(kitId).size());
    }
}

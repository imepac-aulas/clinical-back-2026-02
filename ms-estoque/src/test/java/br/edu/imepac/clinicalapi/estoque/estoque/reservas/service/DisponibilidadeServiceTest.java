package br.edu.imepac.clinicalapi.estoque.estoque.reservas.service;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.DisponibilidadeResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemKit;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.KitProcedimento;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RequisicaoInvalidaException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration.EstoqueGateway;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DisponibilidadeServiceTest {

    @Mock
    private KitProcedimentoRepository kitRepository;
    @Mock
    private ItemKitRepository itemKitRepository;
    @Mock
    private EstoqueGateway estoqueGateway;

    private DisponibilidadeService service;

    private final UUID kitId = UUID.randomUUID();
    private final UUID produtoId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new DisponibilidadeService(kitRepository, itemKitRepository, estoqueGateway);
    }

    private void kitComUmItem(String quantidade) {
        KitProcedimento kit = new KitProcedimento();
        kit.setId(kitId);
        ItemKit item = new ItemKit();
        item.setKitProcedimento(kit);
        item.setProdutoId(produtoId);
        item.setQuantidade(new BigDecimal(quantidade));
        when(kitRepository.findById(kitId)).thenReturn(Optional.of(kit));
        when(itemKitRepository.findByKitProcedimentoId(kitId)).thenReturn(List.of(item));
    }

    @Test
    void produtoDisponivelQuandoSaldoCobreAQuantidade() {
        when(estoqueGateway.consultarSaldoDisponivel(produtoId)).thenReturn(new BigDecimal("80"));

        DisponibilidadeResponse r = service.consultar(produtoId, null, 20);

        assertTrue(r.disponivel());
        assertEquals(1, r.itens().size());
        assertEquals(0, new BigDecimal("80").compareTo(r.itens().get(0).saldoDisponivel()));
    }

    @Test
    void produtoIndisponivelQuandoSaldoMenorQueAQuantidade() {
        when(estoqueGateway.consultarSaldoDisponivel(produtoId)).thenReturn(new BigDecimal("5"));

        assertFalse(service.consultar(produtoId, null, 10).disponivel());
    }

    @Test
    void kitMultiplicaQuantidadeDosItens() {
        kitComUmItem("2");
        when(estoqueGateway.consultarSaldoDisponivel(produtoId)).thenReturn(new BigDecimal("6"));

        DisponibilidadeResponse r = service.consultar(null, kitId, 3);

        assertTrue(r.disponivel());
        assertEquals(0, new BigDecimal("6").compareTo(r.itens().get(0).quantidadeNecessaria()));

        assertFalse(service.consultar(null, kitId, 4).disponivel());
    }

    @Test
    void exigeExatamenteUmDosParametros() {
        assertThrows(RequisicaoInvalidaException.class, () -> service.consultar(null, null, 1));
        assertThrows(RequisicaoInvalidaException.class, () -> service.consultar(produtoId, kitId, 1));
        assertThrows(RequisicaoInvalidaException.class, () -> service.consultar(produtoId, null, 0));
    }

    @Test
    void kitInexistenteLancaNaoEncontrado() {
        when(kitRepository.findById(kitId)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.consultar(null, kitId, 1));
    }
}

package br.edu.imepac.clinicalapi.estoque.estoque.reservas.service;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.config.ReservaProperties;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ConsumirReservaRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.AlocacaoReservaLote;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemKit;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemReserva;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.KitProcedimento;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ReservaEstoque;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.ConflitoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.EstoqueIndisponivelException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RegraNegocioException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration.EstoqueGateway;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration.EstoqueGateway.AlocacaoLote;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.ItemKitRepository;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.KitProcedimentoRepository;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.ReservaEstoqueRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservaServiceTest {

    @Mock
    private ReservaEstoqueRepository reservaRepository;
    @Mock
    private KitProcedimentoRepository kitRepository;
    @Mock
    private ItemKitRepository itemKitRepository;
    @Mock
    private EstoqueGateway estoqueGateway;

    private ReservaService service;

    private final UUID kitId = UUID.randomUUID();
    // IDs fixos: a seringa precede a luva na ordenação do TreeMap.
    private final UUID seringaId = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final UUID luvaId = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private final UUID loteA = UUID.randomUUID();
    private final UUID loteB = UUID.randomUUID();
    private final UUID agendamentoId = UUID.randomUUID();
    private final UUID solicitanteId = UUID.randomUUID();
    private KitProcedimento kit;

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    /** Matcher que compara BigDecimal por valor (ignora escala). */
    private static BigDecimal igual(String valor) {
        return argThat(v -> v != null && v.compareTo(new BigDecimal(valor)) == 0);
    }

    @BeforeEach
    void setUp() {
        service = new ReservaService(reservaRepository, kitRepository, itemKitRepository,
                estoqueGateway, new ReservaProperties());

        kit = new KitProcedimento();
        kit.setId(kitId);
        kit.setNome("Coleta de sangue");
        kit.setAtivo(true);
        when(kitRepository.findById(kitId)).thenReturn(Optional.of(kit));

        // Kit de exemplo: 1 seringa + 2 luvas
        when(itemKitRepository.findByKitProcedimentoId(kitId))
                .thenReturn(List.of(itemKit(seringaId, "1"), itemKit(luvaId, "2")));

        when(reservaRepository.save(any(ReservaEstoque.class))).thenAnswer(inv -> {
            ReservaEstoque r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId(UUID.randomUUID());
            }
            return r;
        });
    }

    private ItemKit itemKit(UUID produtoId, String quantidade) {
        ItemKit item = new ItemKit();
        item.setId(UUID.randomUUID());
        item.setKitProcedimento(kit);
        item.setProdutoId(produtoId);
        item.setQuantidade(bd(quantidade));
        return item;
    }

    private ReservaRequest request(int quantidade, Boolean confirmarAutomaticamente) {
        return new ReservaRequest(agendamentoId, solicitanteId, kitId, quantidade, confirmarAutomaticamente);
    }

    /** Reserva já alocada: 3 seringas (2 no lote A + 1 no lote B). */
    private ReservaEstoque reservaExistente(StatusReserva status) {
        ReservaEstoque reserva = new ReservaEstoque();
        reserva.setId(UUID.randomUUID());
        reserva.setAgendamentoId(agendamentoId);
        reserva.setSolicitanteId(solicitanteId);
        reserva.setCriadaEm(LocalDateTime.now());
        reserva.setExpiraEm(LocalDateTime.now().plusHours(1));
        reserva.setStatus(status);

        ItemReserva item = new ItemReserva();
        item.setProdutoId(seringaId);
        item.setQuantidade(bd("3"));
        item.adicionarAlocacao(alocacao(loteA, "2"));
        item.adicionarAlocacao(alocacao(loteB, "1"));
        reserva.adicionarItem(item);

        when(reservaRepository.findByIdParaAtualizacao(reserva.getId())).thenReturn(Optional.of(reserva));
        when(reservaRepository.findById(reserva.getId())).thenReturn(Optional.of(reserva));
        return reserva;
    }

    private AlocacaoReservaLote alocacao(UUID loteId, String quantidade) {
        AlocacaoReservaLote a = new AlocacaoReservaLote();
        a.setLoteEstoqueId(loteId);
        a.setQuantidadeAlocada(bd(quantidade));
        return a;
    }

    // ------------------------------------------------------- criação da reserva

    @Test
    void reservaComEstoqueSuficienteFicaConfirmadaEBloqueiaPorLote() {
        // 3 kits => 3 seringas e 6 luvas
        when(estoqueGateway.consultarSaldoDisponivel(seringaId)).thenReturn(bd("10"));
        when(estoqueGateway.consultarSaldoDisponivel(luvaId)).thenReturn(bd("10"));
        when(estoqueGateway.bloquearPorLote(eq(seringaId), igual("3")))
                .thenReturn(List.of(new AlocacaoLote(loteA, bd("2")), new AlocacaoLote(loteB, bd("1"))));
        when(estoqueGateway.bloquearPorLote(eq(luvaId), igual("6")))
                .thenReturn(List.of(new AlocacaoLote(loteA, bd("6"))));

        ReservaResponse resposta = service.criar(request(3, null));

        assertNotNull(resposta.reservaId());
        assertEquals(StatusReserva.CONFIRMADA, resposta.status());
        assertEquals("Materiais reservados com sucesso", resposta.mensagem());

        ArgumentCaptor<ReservaEstoque> captor = ArgumentCaptor.forClass(ReservaEstoque.class);
        verify(reservaRepository, times(2)).save(captor.capture());
        ReservaEstoque salva = captor.getValue();
        assertEquals(agendamentoId, salva.getAgendamentoId());
        assertEquals(solicitanteId, salva.getSolicitanteId());
        assertEquals(2, salva.getItens().size());
        assertEquals(2, salva.getItens().stream()
                .filter(item -> seringaId.equals(item.getProdutoId()))
                .findFirst().orElseThrow().getAlocacoes().size());
        assertEquals(1, salva.getItens().stream()
                .filter(item -> luvaId.equals(item.getProdutoId()))
                .findFirst().orElseThrow().getAlocacoes().size());
        // reservar NÃO baixa o estoque físico
        verify(estoqueGateway, never()).baixarBloqueado(any(), any(), any(), any());
    }

    @Test
    void reservaSemConfirmacaoAutomaticaFicaPendenteMasJaBloqueia() {
        when(estoqueGateway.consultarSaldoDisponivel(any())).thenReturn(bd("10"));
        when(estoqueGateway.bloquearPorLote(eq(seringaId), any()))
                .thenReturn(List.of(new AlocacaoLote(loteA, bd("1"))));
        when(estoqueGateway.bloquearPorLote(eq(luvaId), any()))
                .thenReturn(List.of(new AlocacaoLote(loteA, bd("2"))));

        ReservaResponse resposta = service.criar(request(1, false));

        assertEquals(StatusReserva.PENDENTE, resposta.status());
        verify(estoqueGateway).bloquearPorLote(eq(seringaId), igual("1"));
        verify(estoqueGateway).bloquearPorLote(eq(luvaId), igual("2"));
    }

    @Test
    void reservaComEstoqueInsuficienteNaoCriaReservaParcial() {
        when(estoqueGateway.consultarSaldoDisponivel(seringaId)).thenReturn(bd("10"));
        when(estoqueGateway.consultarSaldoDisponivel(luvaId)).thenReturn(bd("2")); // precisa de 6

        EstoqueIndisponivelException ex = assertThrows(EstoqueIndisponivelException.class,
                () -> service.criar(request(3, null)));

        assertEquals(1, ex.getItens().size());
        assertEquals(luvaId, ex.getItens().get(0).produtoId());
        // nada foi bloqueado nem salvo
        verify(estoqueGateway, never()).bloquearPorLote(any(), any());
        verify(reservaRepository, never()).save(any());
    }

    @Test
    void falhaNoMeioDaAlocacaoLiberaOQueJaFoiBloqueado() {
        when(estoqueGateway.consultarSaldoDisponivel(any())).thenReturn(bd("10"));
        when(estoqueGateway.bloquearPorLote(eq(seringaId), any()))
                .thenReturn(List.of(new AlocacaoLote(loteA, bd("1"))));
        when(estoqueGateway.bloquearPorLote(eq(luvaId), any()))
                .thenThrow(new EstoqueIndisponivelException("concorrência: saldo acabou"));

        assertThrows(EstoqueIndisponivelException.class, () -> service.criar(request(1, null)));

        verify(estoqueGateway).liberarBloqueio(eq(loteA), igual("1"));
        verify(reservaRepository, never()).save(any());
    }

    @Test
    void alocacaoComSomaDiferenteDaNecessariaEhRevertida() {
        when(estoqueGateway.consultarSaldoDisponivel(any())).thenReturn(bd("10"));
        when(estoqueGateway.bloquearPorLote(eq(seringaId), any()))
                .thenReturn(List.of(new AlocacaoLote(loteA, bd("1"))));
        when(estoqueGateway.bloquearPorLote(eq(luvaId), any()))
                .thenReturn(List.of(new AlocacaoLote(loteB, bd("1")))); // deveria ser 2

        assertThrows(IllegalStateException.class, () -> service.criar(request(1, null)));

        verify(estoqueGateway).liberarBloqueio(eq(loteA), igual("1"));
        verify(estoqueGateway).liberarBloqueio(eq(loteB), igual("1"));
        verify(reservaRepository, never()).save(any());
    }

    @Test
    void kitInexistenteDesativadoOuVazioNaoGeraReserva() {
        UUID outro = UUID.randomUUID();
        when(kitRepository.findById(outro)).thenReturn(Optional.empty());
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.criar(new ReservaRequest(agendamentoId, solicitanteId, outro, 1, null)));

        kit.setAtivo(false);
        assertThrows(RegraNegocioException.class, () -> service.criar(request(1, null)));

        kit.setAtivo(true);
        when(itemKitRepository.findByKitProcedimentoId(kitId)).thenReturn(List.of());
        assertThrows(RegraNegocioException.class, () -> service.criar(request(1, null)));

        verify(estoqueGateway, never()).bloquearPorLote(any(), any());
    }

    // ----------------------------------------------------------- confirmação

    @Test
    void confirmaReservaPendenteEEhIdempotente() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.PENDENTE);

        assertEquals(StatusReserva.CONFIRMADA, service.confirmar(reserva.getId()).status());
        assertEquals(StatusReserva.CONFIRMADA, service.confirmar(reserva.getId()).status());

        verify(reservaRepository, times(1)).save(reserva);
    }

    @Test
    void naoConfirmaReservaCancelada() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.CANCELADA);

        assertThrows(ConflitoException.class, () -> service.confirmar(reserva.getId()));
    }

    // ----------------------------------------------------------- cancelamento

    @Test
    void cancelamentoLiberaOBloqueioSemBaixarEstoque() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.CONFIRMADA);

        ReservaResponse resposta = service.cancelar(reserva.getId());

        assertEquals(StatusReserva.CANCELADA, resposta.status());
        verify(estoqueGateway).liberarBloqueio(eq(loteA), igual("2"));
        verify(estoqueGateway).liberarBloqueio(eq(loteB), igual("1"));
        verify(estoqueGateway, never()).baixarBloqueado(any(), any(), any(), any());
    }

    @Test
    void cancelamentoRepetidoNaoLiberaDeNovo() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.CONFIRMADA);

        service.cancelar(reserva.getId());
        ReservaResponse segunda = service.cancelar(reserva.getId());

        assertEquals(StatusReserva.CANCELADA, segunda.status());
        verify(estoqueGateway, times(2)).liberarBloqueio(any(), any()); // apenas as 2 alocações da 1ª chamada
    }

    @Test
    void naoCancelaReservaJaConsumida() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.CONSUMIDA);

        assertThrows(ConflitoException.class, () -> service.cancelar(reserva.getId()));
        verify(estoqueGateway, never()).liberarBloqueio(any(), any());
    }

    // ---------------------------------------------------------------- consumo

    @Test
    void consumoDaBaixaFisicaPorLoteEMarcaConsumida() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.CONFIRMADA);
        UUID responsavel = UUID.randomUUID();

        ReservaResponse resposta = service.consumir(reserva.getId(), new ConsumirReservaRequest(responsavel));

        assertEquals(StatusReserva.CONSUMIDA, resposta.status());
        verify(estoqueGateway).baixarBloqueado(eq(loteA), igual("2"), eq(reserva.getId()), eq(responsavel));
        verify(estoqueGateway).baixarBloqueado(eq(loteB), igual("1"), eq(reserva.getId()), eq(responsavel));
        verify(estoqueGateway, never()).liberarBloqueio(any(), any());
    }

    @Test
    void consumoSemResponsavelUsaOSolicitanteDaReserva() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.CONFIRMADA);

        service.consumir(reserva.getId(), null);

        verify(estoqueGateway, times(2)).baixarBloqueado(any(), any(), eq(reserva.getId()), eq(solicitanteId));
    }

    @Test
    void consumoRepetidoNaoGeraSegundaBaixa() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.CONFIRMADA);

        service.consumir(reserva.getId(), null);
        ReservaResponse segunda = service.consumir(reserva.getId(), null);

        assertEquals(StatusReserva.CONSUMIDA, segunda.status());
        // 2 alocações => exatamente 2 baixas no total, mesmo com duas chamadas
        verify(estoqueGateway, times(2)).baixarBloqueado(any(), any(), any(), any());
    }

    @Test
    void naoConsomeReservaPendenteCanceladaOuExpirada() {
        for (StatusReserva status : List.of(StatusReserva.PENDENTE, StatusReserva.CANCELADA, StatusReserva.EXPIRADA)) {
            ReservaEstoque reserva = reservaExistente(status);
            assertThrows(ConflitoException.class, () -> service.consumir(reserva.getId(), null));
        }
        verify(estoqueGateway, never()).baixarBloqueado(any(), any(), any(), any());
    }

    @Test
    void reservaInexistenteLancaNaoEncontrado() {
        UUID id = UUID.randomUUID();
        when(reservaRepository.findByIdParaAtualizacao(id)).thenReturn(Optional.empty());
        when(reservaRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.consumir(id, null));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.cancelar(id));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.confirmar(id));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar(id));
    }

    // -------------------------------------------------------------- expiração

    @Test
    void expiraReservaVencidaELiberaBloqueio() {
        ReservaEstoque reserva = reservaExistente(StatusReserva.CONFIRMADA);
        reserva.setExpiraEm(LocalDateTime.now().minusMinutes(1));

        service.expirar(reserva.getId());

        assertEquals(StatusReserva.EXPIRADA, reserva.getStatus());
        verify(estoqueGateway, times(2)).liberarBloqueio(any(), any());
    }

    @Test
    void naoExpiraReservaAindaValidaNemJaConsumida() {
        ReservaEstoque valida = reservaExistente(StatusReserva.PENDENTE);
        service.expirar(valida.getId());
        assertEquals(StatusReserva.PENDENTE, valida.getStatus());

        ReservaEstoque consumida = reservaExistente(StatusReserva.CONSUMIDA);
        consumida.setExpiraEm(LocalDateTime.now().minusDays(1));
        service.expirar(consumida.getId());
        assertEquals(StatusReserva.CONSUMIDA, consumida.getStatus());

        verify(estoqueGateway, never()).liberarBloqueio(any(), any());
    }
}

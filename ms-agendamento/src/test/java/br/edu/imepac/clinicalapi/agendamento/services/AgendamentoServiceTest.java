package br.edu.imepac.clinicalapi.agendamento.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.BloqueioAgendaRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.CancelamentoItemRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.ComposicaoPrecoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.InsumoPrevistoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoDetalheResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.MudancaStatusRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.ReagendamentoItemRequest;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.exceptions.ConflitoAgendaException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.support.Cenario;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

// cada teste cria um Cenario novo (o JUnit cria uma instância da classe por teste), então um não atrapalha o outro
class AgendamentoServiceTest {

    private final Cenario c = new Cenario();

    private MudancaStatusRequest status(StatusAgendamento novo, String motivo) {
        return new MudancaStatusRequest(novo, c.atendente, motivo);
    }

    // ---------------------------------------------------------- criar

    @Test
    void criaAgendamentoComoAgendadoComHistoricoInicial() {
        c.agendaComHorario(c.medico);

        AgendamentoResponse ag = c.agendar(9, 0);

        assertNotNull(ag.id());
        assertEquals(StatusAgendamento.AGENDADO, ag.status());
        assertEquals(StatusItemAgendamento.AGENDADO, ag.itens().get(0).status());
        assertEquals(1, ag.historico().size());
        assertNull(ag.historico().get(0).statusAnterior());
        assertEquals(StatusAgendamento.AGENDADO, ag.historico().get(0).statusNovo());
    }

    @Test
    void calculaOPrecoQuandoOItemTemComposicao() {
        c.agendaComHorario(c.medico);
        ComposicaoPrecoRequest preco = new ComposicaoPrecoRequest(null, null, null,
                new BigDecimal("200"), new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("80"),
                List.of(new InsumoPrevistoRequest(7L, "un", new BigDecimal("2"), new BigDecimal("15.50"))));
        ItemAgendamentoRequest item = new ItemAgendamentoRequest(
                c.medico, c.procedimento, c.horario(9, 0), c.horario(9, 30), preco);

        AgendamentoResponse ag = c.agendamentos.criar(c.pedido(item));

        assertEquals(new BigDecimal("257.20"), ag.valorTotal());
        assertEquals(new BigDecimal("205.76"), ag.valorConvenio());
        assertEquals(new BigDecimal("51.44"), ag.valorPaciente());
        assertEquals(1, ag.itens().get(0).composicaoPreco().insumosPrevistos().size());
    }

    @Test
    void recusaHorarioQueConflitaComOutroAtendimento() {
        c.agendaComHorario(c.medico);
        c.agendar(9, 0);

        assertThrows(ConflitoAgendaException.class, () -> c.agendar(9, 0));
        assertThrows(ConflitoAgendaException.class, () -> c.agendar(9, 15));
    }

    @Test
    void aceitaHorarioColadoNoAnterior() {
        c.agendaComHorario(c.medico);
        c.agendar(9, 0);

        assertEquals(StatusAgendamento.AGENDADO, c.agendar(9, 30).status());
    }

    @Test
    void recusaHorarioForaDaDisponibilidade() {
        c.agendaComHorario(c.medico);

        assertThrows(RegraNegocioException.class, () -> c.agendar(13, 0));
    }

    @Test
    void recusaDiaSemDisponibilidade() {
        c.agendaComHorario(c.medico);
        LocalDate terca = c.segunda.plusDays(1);

        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.criar(c.pedido(c.medico, terca.atTime(9, 0), terca.atTime(9, 30))));
    }

    @Test
    void recusaHorarioNoPassado() {
        c.agendaComHorario(c.medico);
        LocalDate passado = LocalDate.now().minusDays(7);

        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.criar(c.pedido(c.medico, passado.atTime(9, 0), passado.atTime(9, 30))));
    }

    @Test
    void recusaMedicoSemAgenda() {
        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.criar(c.pedido(99L, c.horario(9, 0), c.horario(9, 30))));
    }

    @Test
    void recusaAgendaInativa() {
        Long agendaId = c.agendaComHorario(c.medico).id();
        c.agendas.alterarAtivo(agendaId, false);

        assertThrows(RegraNegocioException.class, () -> c.agendar(9, 0));
    }

    @Test
    void recusaHorarioDentroDeBloqueio() {
        Long agendaId = c.agendaComHorario(c.medico).id();
        c.agendas.adicionarBloqueio(agendaId, new BloqueioAgendaRequest(c.horario(10, 0), c.horario(11, 0), "reunião"));

        assertThrows(RegraNegocioException.class, () -> c.agendar(10, 15));
    }

    @Test
    void semCarteirinhaUsaADoCadastroDoPacienteNoAdministrativo() {
        c.agendaComHorario(c.medico);
        AgendamentoRequest pedido = new AgendamentoRequest(c.paciente, c.atendente, c.convenio, " ", null,
                List.of(c.item(c.medico, c.horario(9, 0), c.horario(9, 30))));

        assertEquals("123", c.agendamentos.criar(pedido).numeroCarteirinha());
    }

    @Test
    void recusaItensDoMesmoMedicoQueSeChocamNaMesmaRequisicao() {
        c.agendaComHorario(c.medico);
        AgendamentoRequest pedido = c.pedido(
                c.item(c.medico, c.horario(9, 0), c.horario(9, 30)),
                c.item(c.medico, c.horario(9, 15), c.horario(9, 45)));

        assertThrows(RegraNegocioException.class, () -> c.agendamentos.criar(pedido));
    }

    @Test
    void recusaFimAntesDoInicio() {
        c.agendaComHorario(c.medico);

        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.criar(c.pedido(c.medico, c.horario(10, 30), c.horario(10, 0))));
    }

    @Test
    void recusaAtendimentoQueAtravessaAMeiaNoite() {
        c.agendaComHorario(c.medico);

        assertThrows(RegraNegocioException.class, () -> c.agendamentos.criar(
                c.pedido(c.medico, c.horario(23, 0), c.segunda.plusDays(1).atTime(1, 0))));
    }

    // ----------------------------------------------------------- status

    @Test
    void confirmarPropagaOStatusParaOsItensEGravaHistorico() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendar(9, 0);

        AgendamentoResponse confirmado = c.agendamentos.alterarStatus(ag.id(), status(StatusAgendamento.CONFIRMADO, "ligou"));

        assertEquals(StatusAgendamento.CONFIRMADO, confirmado.status());
        assertEquals(StatusItemAgendamento.CONFIRMADO, confirmado.itens().get(0).status());
        assertEquals(2, confirmado.historico().size());
        assertEquals(StatusAgendamento.AGENDADO, confirmado.historico().get(1).statusAnterior());
    }

    @Test
    void recusaMudancaDeStatusInvalida() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendar(9, 0);

        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.alterarStatus(ag.id(), status(StatusAgendamento.REALIZADO, null)));
        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.alterarStatus(ag.id(), status(StatusAgendamento.AGENDADO, null)));
    }

    @Test
    void exigeMotivoParaCancelar() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendar(9, 0);

        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.alterarStatus(ag.id(), status(StatusAgendamento.CANCELADO, " ")));
    }

    @Test
    void cancelarLiberaOHorarioENaoDeixaMaisAlterar() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendar(9, 0);

        AgendamentoResponse cancelado = c.agendamentos.alterarStatus(ag.id(), status(StatusAgendamento.CANCELADO, "desistiu"));

        assertEquals(StatusAgendamento.CANCELADO, cancelado.status());
        assertEquals(StatusItemAgendamento.CANCELADO, cancelado.itens().get(0).status());
        assertEquals(0, cancelado.valorTotal().signum());
        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.alterarStatus(ag.id(), status(StatusAgendamento.CONFIRMADO, null)));
        assertEquals(StatusAgendamento.AGENDADO, c.agendar(9, 0).status());
    }

    // ---------------------------------------------------- itens

    private AgendamentoResponse agendamentoComDoisItens() {
        c.agendaComHorario(c.medico);
        return c.agendamentos.criar(c.pedido(
                c.item(c.medico, c.horario(9, 0), c.horario(9, 30)),
                c.item(c.medico, c.horario(10, 0), c.horario(10, 30))));
    }

    @Test
    void cancelarUmItemMantemOAgendamentoAbertoECancelarOUltimoCancelaTudo() {
        AgendamentoResponse ag = agendamentoComDoisItens();
        Long item1 = ag.itens().get(0).id();
        Long item2 = ag.itens().get(1).id();

        AgendamentoResponse r1 = c.agendamentos.cancelarItem(ag.id(), item1, new CancelamentoItemRequest(c.atendente, "erro"));
        assertEquals(StatusAgendamento.AGENDADO, r1.status());
        assertEquals(StatusItemAgendamento.CANCELADO, r1.itens().get(0).status());
        assertEquals(StatusItemAgendamento.AGENDADO, r1.itens().get(1).status());

        AgendamentoResponse r2 = c.agendamentos.cancelarItem(ag.id(), item2, new CancelamentoItemRequest(c.atendente, "desistiu"));
        assertEquals(StatusAgendamento.CANCELADO, r2.status());
        // criação + dois itens cancelados + cancelamento do agendamento
        assertEquals(4, c.agendamentos.historico(ag.id()).size());
    }

    @Test
    void naoCancelaItemJaCanceladoNemItemDeOutroAgendamento() {
        AgendamentoResponse ag = agendamentoComDoisItens();
        Long item1 = ag.itens().get(0).id();
        c.agendamentos.cancelarItem(ag.id(), item1, new CancelamentoItemRequest(c.atendente, "erro"));

        assertThrows(RegraNegocioException.class,
                () -> c.agendamentos.cancelarItem(ag.id(), item1, new CancelamentoItemRequest(c.atendente, "de novo")));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> c.agendamentos.cancelarItem(ag.id(), 999999L, new CancelamentoItemRequest(c.atendente, "x")));
    }

    @Test
    void reagendarPodeUsarParteDoProprioHorarioEFicaNoHistorico() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendar(9, 0);
        Long itemId = ag.itens().get(0).id();

        AgendamentoResponse r = c.agendamentos.reagendarItem(ag.id(), itemId,
                new ReagendamentoItemRequest(c.atendente, c.horario(9, 15), c.horario(9, 45), "pediu"));

        assertEquals(c.horario(9, 15), r.itens().get(0).inicio());
        String ultimoMotivo = r.historico().get(r.historico().size() - 1).motivo();
        assertTrue(ultimoMotivo.contains("reagendado"));
    }

    @Test
    void reagendarParaHorarioInvalidoEhRecusado() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendar(9, 0);
        c.agendar(10, 0);
        Long itemId = ag.itens().get(0).id();

        assertThrows(RegraNegocioException.class, () -> c.agendamentos.reagendarItem(ag.id(), itemId,
                new ReagendamentoItemRequest(c.atendente, c.horario(19, 0), c.horario(19, 30), null)));
        assertThrows(ConflitoAgendaException.class, () -> c.agendamentos.reagendarItem(ag.id(), itemId,
                new ReagendamentoItemRequest(c.atendente, c.horario(10, 15), c.horario(10, 45), null)));
    }

    // -------------------------------------------------- consultas

    @Test
    void buscarItemPorIdTrazOsDadosDoAgendamento() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendar(9, 0);

        ItemAgendamentoDetalheResponse item = c.agendamentos.buscarItemPorId(ag.itens().get(0).id());

        assertEquals(ag.id(), item.agendamentoId());
        assertEquals(c.paciente, item.pacienteId());
        assertEquals(c.medico, item.medicoId());
        assertEquals(c.procedimento, item.procedimentoId());
        assertEquals(StatusAgendamento.AGENDADO, item.statusAgendamento());
        assertThrows(RecursoNaoEncontradoException.class, () -> c.agendamentos.buscarItemPorId(999999L));
    }

    @Test
    void listaComFiltros() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse primeiro = c.agendar(9, 0);
        c.agendar(10, 0);
        c.agendamentos.alterarStatus(primeiro.id(), status(StatusAgendamento.CONFIRMADO, null));

        assertEquals(2, c.agendamentos.listar(c.paciente, null, null).size());
        assertEquals(1, c.agendamentos.listar(null, c.medico, StatusAgendamento.CONFIRMADO).size());
        assertEquals(1, c.agendamentos.listar(null, null, StatusAgendamento.AGENDADO).size());
        assertEquals(0, c.agendamentos.listar(null, 99L, null).size());
        assertThrows(RecursoNaoEncontradoException.class, () -> c.agendamentos.buscarPorId(999999L));
    }
}

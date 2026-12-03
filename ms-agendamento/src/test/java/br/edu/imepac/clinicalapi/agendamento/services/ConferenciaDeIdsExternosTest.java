package br.edu.imepac.clinicalapi.agendamento.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoAtualizacaoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ComposicaoPrecoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.InsumoPrevistoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.ReagendamentoItemRequest;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoIndisponivelException;
import br.edu.imepac.clinicalapi.agendamento.support.AdministrativoFalso;
import br.edu.imepac.clinicalapi.agendamento.support.Cenario;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

// AgendamentoService conferindo os cadastros no ms-administrativo (falso, sem rede).
// no AdministrativoFalso: paciente 2, médico 1 (especialidade 10), procedimento 5 (especialidade 10),
// insumo 7, convênio 4 do paciente 2 com a carteirinha "123"
class ConferenciaDeIdsExternosTest {

    private final Cenario c = new Cenario();

    private AgendamentoRequest pedido(Long pacienteId, Long procedimentoId, Long insumoId, String carteirinha) {
        ComposicaoPrecoRequest preco = new ComposicaoPrecoRequest(null, null, null, new BigDecimal("100"),
                null, null, null, List.of(new InsumoPrevistoRequest(insumoId, "un", BigDecimal.ONE, BigDecimal.TEN)));
        ItemAgendamentoRequest item = new ItemAgendamentoRequest(c.medico, procedimentoId,
                c.horario(9, 0), c.horario(9, 30), preco);
        return new AgendamentoRequest(pacienteId, c.atendente, c.convenio, carteirinha, null, List.of(item));
    }

    private AgendamentoRequest pedidoValido() {
        return pedido(c.paciente, c.procedimento, 7L, "123");
    }

    private String erro(AgendamentoRequest pedido) {
        return assertThrows(RegraNegocioException.class, () -> c.agendamentos.criar(pedido)).getMessage();
    }

    @Test
    void criaQuandoTudoConfereEGuardaASalaDoHorarioDeAtendimento() {
        c.agendaComHorario(c.medico);
        c.administrativo.chamadas.clear();

        AgendamentoResponse ag = c.agendamentos.criar(pedidoValido());

        assertEquals(c.sala, ag.itens().get(0).salaId());
        assertTrue(c.administrativo.chamadas.containsAll(List.of(
                "situacaoPaciente 2", "situacaoMedico 1", "procedimento 5", "medicoAtende 1 10", "insumo 7",
                "conveniosVigentes 2 " + c.segunda, "agendaDoMedico 1 " + c.segunda)));
    }

    @Test
    void recusaPacienteQueNaoExisteOuEstaInativoENaoSalvaNada() {
        c.agendaComHorario(c.medico);
        c.administrativo.pacientes.put(8L, false);

        assertEquals("Paciente 99 não encontrado no ms-administrativo.", erro(pedido(99L, c.procedimento, 7L, null)));
        assertEquals("Paciente 8 está inativo no ms-administrativo.", erro(pedido(8L, c.procedimento, 7L, null)));
        assertTrue(c.agendamentos.listar(null, null, null).isEmpty());
    }

    @Test
    void recusaMedicoInativadoNoAdministrativo() {
        c.agendaComHorario(c.medico);
        c.administrativo.medicos.put(c.medico, false);

        assertEquals("Médico 1 está inativo no ms-administrativo.", erro(pedidoValido()));
    }

    @Test
    void recusaProcedimentoQueNaoExisteInativoOuDeEspecialidadeQueOMedicoNaoAtende() {
        c.agendaComHorario(c.medico);
        c.administrativo.procedimentos.put(6L, AdministrativoFalso.procedimento(6L, 10L, false));
        c.administrativo.procedimentos.put(9L, AdministrativoFalso.procedimento(9L, 30L, true));

        assertEquals("Procedimento 77 não encontrado no ms-administrativo.", erro(pedido(c.paciente, 77L, 7L, null)));
        assertEquals("Procedimento 6 está inativo no ms-administrativo.", erro(pedido(c.paciente, 6L, 7L, null)));
        assertEquals("O médico 1 não atende a especialidade Especialidade 30, exigida pelo procedimento 9 (Consulta 9).",
                erro(pedido(c.paciente, 9L, 7L, null)));

        c.administrativo.especialidadesDoMedico.put(c.medico, Set.of(10L, 30L));
        assertEquals(1, c.agendamentos.criar(pedido(c.paciente, 9L, 7L, null)).itens().size());
    }

    @Test
    void recusaInsumoQueNaoExisteOuEstaInativo() {
        c.agendaComHorario(c.medico);
        c.administrativo.insumos.put(8L, AdministrativoFalso.insumo(8L, false));

        assertEquals("Insumo 99 não encontrado no ms-administrativo.", erro(pedido(c.paciente, c.procedimento, 99L, null)));
        assertEquals("Insumo 8 está inativo no ms-administrativo.", erro(pedido(c.paciente, c.procedimento, 8L, null)));
    }

    @Test
    void convenioPrecisaEstarVigenteNoDiaDoAtendimentoEACarteirinhaConferir() {
        c.agendaComHorario(c.medico);

        assertTrue(erro(pedido(c.paciente, c.procedimento, 7L, "999")).startsWith("A carteirinha informada (999)"));

        // carteirinha vence antes do dia do atendimento
        c.administrativo.vinculos.clear();
        c.administrativo.vinculos.add(AdministrativoFalso.vinculo(c.paciente, c.convenio, "123", c.segunda.minusDays(1)));
        assertTrue(erro(pedidoValido()).startsWith("O paciente 2 não tem o convênio 4 vigente em"));
    }

    @Test
    void trocarConvenioConfereSeOPacienteTemONovoConvenio() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendamentos.criar(pedidoValido());

        assertThrows(RegraNegocioException.class, () -> c.agendamentos.atualizar(ag.id(),
                new AgendamentoAtualizacaoRequest(77L, "999", null)));
        assertEquals(c.convenio, c.agendamentos.buscarPorId(ag.id()).convenioId());

        c.administrativo.vinculos.add(AdministrativoFalso.vinculo(c.paciente, 77L, "999", null));
        assertEquals(77L, c.agendamentos.atualizar(ag.id(),
                new AgendamentoAtualizacaoRequest(77L, null, "trocou de plano")).convenioId());
        assertEquals("999", c.agendamentos.buscarPorId(ag.id()).numeroCarteirinha());
    }

    @Test
    void mudarSoAsObservacoesNaoChamaOAdministrativo() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendamentos.criar(pedidoValido());
        c.administrativo.foraDoAr = true;

        assertEquals("ok", c.agendamentos.atualizar(ag.id(),
                new AgendamentoAtualizacaoRequest(c.convenio, "123", "ok")).observacoes());
    }

    @Test
    void reagendarParaOutroDiaUsaOHorarioDeAtendimentoDaqueleDia() {
        c.agendaComHorario(c.medico);
        c.administrativo.atende(c.medico, DayOfWeek.WEDNESDAY, LocalTime.of(14, 0), LocalTime.of(18, 0), 30L);
        AgendamentoResponse ag = c.agendamentos.criar(pedidoValido());
        Long itemId = ag.itens().get(0).id();

        AgendamentoResponse r = c.agendamentos.reagendarItem(ag.id(), itemId, new ReagendamentoItemRequest(
                c.atendente, c.segunda.plusDays(2).atTime(15, 0), c.segunda.plusDays(2).atTime(15, 30), null));

        assertEquals(30L, r.itens().get(0).salaId());
        assertThrows(RegraNegocioException.class, () -> c.agendamentos.reagendarItem(ag.id(), itemId,
                new ReagendamentoItemRequest(c.atendente, c.segunda.plusDays(2).atTime(9, 0),
                        c.segunda.plusDays(2).atTime(9, 30), null)));
    }

    @Test
    void administrativoForaDoArImpedeCriarComErro503() {
        c.agendaComHorario(c.medico);
        c.administrativo.foraDoAr = true;

        assertThrows(IntegracaoIndisponivelException.class, () -> c.agendamentos.criar(pedidoValido()));
        assertTrue(c.agendamentos.listar(null, null, null).isEmpty());
    }

    @Test
    void horarioInvalidoEhRecusadoAntesDeChamarOAdministrativo() {
        c.agendaComHorario(c.medico);
        c.administrativo.chamadas.clear();

        assertThrows(RegraNegocioException.class, () -> c.agendamentos.criar(
                c.pedido(c.medico, c.horario(10, 30), c.horario(10, 0))));
        assertTrue(c.administrativo.chamadas.isEmpty());
    }
}

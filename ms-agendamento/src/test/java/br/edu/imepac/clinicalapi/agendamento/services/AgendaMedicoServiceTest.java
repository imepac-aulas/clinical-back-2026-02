package br.edu.imepac.clinicalapi.agendamento.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.BloqueioAgendaRequest;
import br.edu.imepac.clinicalapi.agendamento.exceptions.ConflitoAgendaException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.support.Cenario;
import org.junit.jupiter.api.Test;

class AgendaMedicoServiceTest {

    private final Cenario c = new Cenario();

    @Test
    void criaAgendaAtivaESoUmaPorMedico() {
        AgendaMedicoResponse agenda = c.agendas.criar(new AgendaMedicoRequest(c.medico, null));

        assertNotNull(agenda.id());
        assertTrue(agenda.ativo());
        assertThrows(ConflitoAgendaException.class, () -> c.agendas.criar(new AgendaMedicoRequest(c.medico, true)));
    }

    @Test
    void naoBloqueiaPeriodoComAtendimentoMasBloqueiaPeriodoLivre() {
        Long agendaId = c.agendaComHorario(c.medico).id();
        c.agendar(9, 0);

        assertThrows(ConflitoAgendaException.class, () -> c.agendas.adicionarBloqueio(agendaId,
                new BloqueioAgendaRequest(c.horario(9, 0), c.horario(9, 10), "x")));

        AgendaMedicoResponse agenda = c.agendas.adicionarBloqueio(agendaId,
                new BloqueioAgendaRequest(c.horario(11, 0), c.horario(11, 30), "reunião"));
        assertEquals(1, agenda.bloqueios().size());
        assertNotNull(agenda.bloqueios().get(0).id());
    }

    @Test
    void recusaBloqueioComFimAntesDoInicio() {
        Long agendaId = c.agendaComHorario(c.medico).id();

        assertThrows(RegraNegocioException.class, () -> c.agendas.adicionarBloqueio(agendaId,
                new BloqueioAgendaRequest(c.horario(11, 30), c.horario(11, 0), null)));
    }

    @Test
    void removeBloqueioEDaErroSeNaoExistir() {
        Long agendaId = c.agendaComHorario(c.medico).id();
        AgendaMedicoResponse agenda = c.agendas.adicionarBloqueio(agendaId,
                new BloqueioAgendaRequest(c.horario(11, 0), c.horario(11, 30), "reunião"));
        Long bloqueioId = agenda.bloqueios().get(0).id();

        c.agendas.removerBloqueio(agendaId, bloqueioId);

        assertTrue(c.agendas.buscarPorId(agendaId).bloqueios().isEmpty());
        assertThrows(RecursoNaoEncontradoException.class, () -> c.agendas.removerBloqueio(agendaId, 999999L));
    }

    @Test
    void inativaAAgendaEBuscaPorMedico() {
        Long agendaId = c.agendaComHorario(c.medico).id();

        assertFalse(c.agendas.alterarAtivo(agendaId, false).ativo());
        assertEquals(agendaId, c.agendas.buscarPorMedico(c.medico).id());
        assertThrows(RecursoNaoEncontradoException.class, () -> c.agendas.buscarPorMedico(99L));
    }

    // ------------------------------------------------ ms-administrativo

    @Test
    void recusaAgendaDeMedicoQueNaoExisteOuEstaInativoNoAdministrativo() {
        RegraNegocioException naoExiste = assertThrows(RegraNegocioException.class,
                () -> c.agendas.criar(new AgendaMedicoRequest(42L, true)));
        assertEquals("Médico 42 não encontrado no ms-administrativo.", naoExiste.getMessage());

        c.administrativo.medicos.put(43L, false);
        RegraNegocioException inativo = assertThrows(RegraNegocioException.class,
                () -> c.agendas.criar(new AgendaMedicoRequest(43L, true)));
        assertEquals("Médico 43 está inativo no ms-administrativo.", inativo.getMessage());
    }

    @Test
    void desativarPorMedicoDesligaAAgendaUmaVezSo() {
        Long agendaId = c.agendaComHorario(c.medico).id();
        c.agendar(9, 0);

        assertTrue(c.agendas.desativarPorMedico(c.medico, "medico.inativado"));
        assertFalse(c.agendas.buscarPorId(agendaId).ativo());
        // evento repetido (o RabbitMQ entrega "pelo menos uma vez") e médico sem agenda não fazem nada
        assertFalse(c.agendas.desativarPorMedico(c.medico, "medico.inativado"));
        assertFalse(c.agendas.desativarPorMedico(99L, "medico.removido"));
    }
}

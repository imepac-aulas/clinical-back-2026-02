package br.edu.imepac.clinicalapi.agendamento.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.BloqueioAgendaRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.HorariosLivresResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.MudancaStatusRequest;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.support.Cenario;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

// agenda do médico 1: segunda das 08:00 às 12:00 (Cenario.agendaComHorario)
class HorariosLivresTest {

    private final Cenario c = new Cenario();

    private List<String> horas(HorariosLivresResponse resposta) {
        return resposta.horarios().stream().map(h -> h.inicio().toLocalTime().toString()).toList();
    }

    @Test
    void semNadaMarcadoDivideADisponibilidadeInteira() {
        c.agendaComHorario(c.medico);

        HorariosLivresResponse livres = c.agendas.horariosLivres(c.medico, c.segunda, 60);

        assertTrue(livres.agendaAtiva());
        assertEquals(List.of("08:00", "09:00", "10:00", "11:00"), horas(livres));
        assertEquals(c.horario(9, 0).plusMinutes(60), livres.horarios().get(1).fim());
    }

    @Test
    void tiraAtendimentosMarcadosEBloqueios() {
        AgendaMedicoResponse agenda = c.agendaComHorario(c.medico);
        c.agendar(9, 0); // ocupa 09:00-09:30
        c.agendas.adicionarBloqueio(agenda.id(),
                new BloqueioAgendaRequest(c.horario(11, 0), c.horario(12, 0), "reunião"));

        HorariosLivresResponse livres = c.agendas.horariosLivres(c.medico, c.segunda, 30);

        assertEquals(List.of("08:00", "08:30", "09:30", "10:00", "10:30"), horas(livres));
    }

    @Test
    void horarioQueSoEncostaNumAtendimentoContinuaLivreMasOQueCruzaNao() {
        c.agendaComHorario(c.medico);
        c.agendar(9, 0); // 09:00-09:30

        // de 45 em 45: 08:00, 08:45 (bate em 09:00), 09:30, 10:15, 11:00 (11:45 passaria do fim)
        HorariosLivresResponse livres = c.agendas.horariosLivres(c.medico, c.segunda, 45);

        assertEquals(List.of("08:00", "09:30", "10:15", "11:00"), horas(livres));
    }

    @Test
    void atendimentoCanceladoLiberaOHorario() {
        c.agendaComHorario(c.medico);
        AgendamentoResponse ag = c.agendar(9, 0);
        c.agendamentos.alterarStatus(ag.id(),
                new MudancaStatusRequest(StatusAgendamento.CANCELADO, c.atendente, "paciente desistiu"));

        assertTrue(horas(c.agendas.horariosLivres(c.medico, c.segunda, 30)).contains("09:00"));
    }

    @Test
    void diaSemDisponibilidadeOuAgendaInativaNaoTemHorarios() {
        AgendaMedicoResponse agenda = c.agendaComHorario(c.medico);

        assertTrue(c.agendas.horariosLivres(c.medico, c.segunda.plusDays(1), 30).horarios().isEmpty());

        c.agendas.alterarAtivo(agenda.id(), false);
        HorariosLivresResponse inativa = c.agendas.horariosLivres(c.medico, c.segunda, 30);
        assertFalse(inativa.agendaAtiva());
        assertTrue(inativa.horarios().isEmpty());
    }

    @Test
    void medicoSemAgendaEDuracaoForaDoLimiteSaoRecusados() {
        c.agendaComHorario(c.medico);

        assertThrows(RecursoNaoEncontradoException.class, () -> c.agendas.horariosLivres(99L, c.segunda, 30));
        assertThrows(RegraNegocioException.class, () -> c.agendas.horariosLivres(c.medico, c.segunda, 2));
        assertThrows(RegraNegocioException.class, () -> c.agendas.horariosLivres(c.medico, c.segunda, 600));
    }

    @Test
    void todoHorarioLivreListadoPodeSerAgendadoDeVerdade() {
        c.agendaComHorario(c.medico);
        c.agendar(10, 0);

        for (HorariosLivresResponse.Horario h : c.agendas.horariosLivres(c.medico, c.segunda, 30).horarios()) {
            c.agendamentos.criar(c.pedido(c.medico, h.inicio(), h.fim()));
        }

        assertTrue(c.agendas.horariosLivres(c.medico, c.segunda, 30).horarios().isEmpty());
    }

    @Test
    void cadaHorarioLivreTrazASalaDoAdministrativoESemRepetir() {
        c.agendaComHorario(c.medico); // segunda 08-12, sala 20
        // horário extra que se cruza com o primeiro (11-13, sala 21): 11:00 não pode sair duas vezes
        c.administrativo.atende(c.medico, DayOfWeek.MONDAY,
                LocalTime.of(11, 0), LocalTime.of(13, 0), 21L);

        HorariosLivresResponse livres = c.agendas.horariosLivres(c.medico, c.segunda, 60);

        assertEquals(List.of("08:00", "09:00", "10:00", "11:00", "12:00"), horas(livres));
        assertEquals(c.sala, livres.horarios().get(0).salaId());
        assertEquals(21L, livres.horarios().get(4).salaId());
    }
}

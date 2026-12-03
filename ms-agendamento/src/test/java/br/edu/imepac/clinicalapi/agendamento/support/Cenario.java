package br.edu.imepac.clinicalapi.agendamento.support;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.integracao.ValidadorReferencias;
import br.edu.imepac.clinicalapi.agendamento.mapper.AgendaMedicoMapper;
import br.edu.imepac.clinicalapi.agendamento.mapper.AgendamentoMapper;
import br.edu.imepac.clinicalapi.agendamento.services.AgendaMedicoService;
import br.edu.imepac.clinicalapi.agendamento.services.AgendamentoService;
import br.edu.imepac.clinicalapi.agendamento.services.PrecoService;
import br.edu.imepac.clinicalapi.agendamento.validation.ValidadorAgenda;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

// monta os serviços de verdade em cima dos repositórios em memória e de um ms-administrativo falso (sem rede),
// e tem uns atalhos pra montar os pedidos. os ids (médico 1, paciente 2...) são os cadastrados no AdministrativoFalso
public class Cenario {

    public final Long medico = 1L;
    public final Long paciente = 2L;
    public final Long atendente = 3L;
    public final Long procedimento = 5L;
    public final Long convenio = 4L;
    public final Long sala = 20L;

    // uma segunda-feira daqui a uma semana ou mais, pra o horário nunca cair no passado
    public final LocalDate segunda = LocalDate.now().plusDays(7).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

    public final AdministrativoFalso administrativo = new AdministrativoFalso();
    public final AgendamentoService agendamentos;
    public final AgendaMedicoService agendas;

    public final Clock relogio = Clock.systemDefaultZone();

    public Cenario() {
        RepositoriosEmMemoria repos = new RepositoriosEmMemoria();
        ValidadorReferencias referencias = new ValidadorReferencias(administrativo);
        ValidadorAgenda validador = new ValidadorAgenda(repos.agendaRepository, repos.bloqueioRepository,
                repos.itemRepository, administrativo, relogio);
        agendamentos = new AgendamentoService(repos.agendamentoRepository, repos.itemRepository, validador,
                new PrecoService(relogio), new AgendamentoMapper(), referencias, relogio);
        agendas = new AgendaMedicoService(repos.agendaRepository, repos.itemRepository, new AgendaMedicoMapper(),
                referencias, validador, relogio);
    }

    public LocalDateTime horario(int hora, int minuto) {
        return segunda.atTime(hora, minuto);
    }

    // agenda do médico no agendamento + horário de atendimento no ms-administrativo: segunda, 08:00 às 12:00, sala 20
    public AgendaMedicoResponse agendaComHorario(Long medicoId) {
        administrativo.atende(medicoId, DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0), sala);
        return agendas.criar(new AgendaMedicoRequest(medicoId, true));
    }

    public ItemAgendamentoRequest item(Long medicoId, LocalDateTime inicio, LocalDateTime fim) {
        return new ItemAgendamentoRequest(medicoId, procedimento, inicio, fim, null);
    }

    public AgendamentoRequest pedido(ItemAgendamentoRequest... itens) {
        return new AgendamentoRequest(paciente, atendente, null, null, null, List.of(itens));
    }

    public AgendamentoRequest pedido(Long medicoId, LocalDateTime inicio, LocalDateTime fim) {
        return pedido(item(medicoId, inicio, fim));
    }

    // agendamento de 30 minutos do médico 1 na segunda, no horário informado
    public AgendamentoResponse agendar(int hora, int minuto) {
        LocalDateTime inicio = horario(hora, minuto);
        return agendamentos.criar(pedido(medico, inicio, inicio.plusMinutes(30)));
    }
}

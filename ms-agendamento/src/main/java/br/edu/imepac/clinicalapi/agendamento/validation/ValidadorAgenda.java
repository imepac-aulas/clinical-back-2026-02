package br.edu.imepac.clinicalapi.agendamento.validation;

import br.edu.imepac.clinicalapi.agendamento.entities.AgendaMedico;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.exceptions.ConflitoAgendaException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.ClienteAdministrativo;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.HorarioAtendimentoAdm;
import br.edu.imepac.clinicalapi.agendamento.repositories.AgendaMedicoRepository;
import br.edu.imepac.clinicalapi.agendamento.repositories.BloqueioAgendaRepository;
import br.edu.imepac.clinicalapi.agendamento.repositories.ItemAgendamentoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import org.springframework.stereotype.Component;

@Component
public class ValidadorAgenda {

    // usado quando o item é novo e não tem nenhum item pra ignorar na checagem de conflito
    public static final Long SEM_ITEM = -1L;

    private final AgendaMedicoRepository agendaRepository;
    private final BloqueioAgendaRepository bloqueioRepository;
    private final ItemAgendamentoRepository itemRepository;
    private final ClienteAdministrativo administrativo;
    private final Clock relogio;

    public ValidadorAgenda(AgendaMedicoRepository agendaRepository,
                           BloqueioAgendaRepository bloqueioRepository,
                           ItemAgendamentoRepository itemRepository,
                           ClienteAdministrativo administrativo,
                           Clock relogio) {
        this.agendaRepository = agendaRepository;
        this.bloqueioRepository = bloqueioRepository;
        this.itemRepository = itemRepository;
        this.administrativo = administrativo;
        this.relogio = relogio;
    }

    // horários em que o médico atende na data, vindos do ms-administrativo (GET /disponibilidades/agenda).
    // o ms-administrativo já tira as folgas cadastradas lá e soma os horários extras. ordenados pelo início.
    // chamar ANTES de travarAgendas, pra não segurar a trava do banco enquanto espera a rede
    public List<HorarioAtendimentoAdm> horariosDeAtendimento(Long medicoId, LocalDate data) {
        return administrativo.agendaDoMedico(medicoId, data).stream()
                .filter(HorarioAtendimentoAdm::valeParaAtender)
                .sorted(Comparator.comparing(HorarioAtendimentoAdm::horaInicial))
                .toList();
    }

    // chamar antes de validar os horários. trava a agenda de cada médico até o fim da transação.
    // trava em ordem crescente de id pra dois pedidos com os mesmos médicos não ficarem esperando um ao outro
    public void travarAgendas(Collection<Long> medicoIds) {
        for (Long medicoId : new TreeSet<>(medicoIds)) {
            agendaRepository.buscarPorMedicoParaAtualizar(medicoId);
        }
    }

    // junta todas as regras de horário e devolve o horário de atendimento (com a sala) em que o item se encaixa.
    // horariosDoDia = horariosDeAtendimento(medicoId, inicio.toLocalDate())
    public HorarioAtendimentoAdm validarHorario(Long medicoId, LocalDateTime inicio, LocalDateTime fim,
                                                Long ignorarItemId, List<HorarioAtendimentoAdm> horariosDoDia) {
        validarIntervalo(inicio, fim);

        AgendaMedico agenda = agendaRepository.findByMedicoId(medicoId)
                .orElseThrow(() -> new RegraNegocioException(
                        "O médico " + medicoId + " não possui agenda cadastrada."));

        if (!Boolean.TRUE.equals(agenda.getAtivo())) {
            throw new RegraNegocioException("A agenda do médico " + medicoId + " está inativa.");
        }

        // o horário tem que caber inteiro num horário de atendimento do médico naquele dia
        HorarioAtendimentoAdm encaixe = horariosDoDia.stream()
                .filter(h -> h.cobre(inicio.toLocalTime(), fim.toLocalTime()))
                .findFirst()
                .orElseThrow(() -> new RegraNegocioException(
                        "O horário solicitado está fora da disponibilidade do médico " + medicoId
                                + " cadastrada no ms-administrativo."));

        // não pode bater com nenhum bloqueio da agenda
        if (bloqueioRepository.contarSobrepostos(agenda.getId(), inicio, fim) > 0) {
            throw new RegraNegocioException("A agenda do médico " + medicoId
                    + " está bloqueada em parte ou todo o período solicitado.");
        }

        // nem com outro atendimento do mesmo médico que não esteja cancelado
        if (itemRepository.contarConflitos(medicoId, inicio, fim, ignorarItemId,
                StatusItemAgendamento.CANCELADO) > 0) {
            throw new ConflitoAgendaException(
                    "O médico " + medicoId + " já possui atendimento nesse horário.");
        }
        return encaixe;
    }

    // regras que só olham as datas, não vão no banco nem na rede
    public void validarIntervalo(LocalDateTime inicio, LocalDateTime fim) {
        if (!fim.isAfter(inicio)) {
            throw new RegraNegocioException("O fim do atendimento deve ser depois do início.");
        }
        if (!inicio.toLocalDate().equals(fim.toLocalDate())) {
            throw new RegraNegocioException("O atendimento deve começar e terminar no mesmo dia.");
        }
        if (inicio.isBefore(LocalDateTime.now(relogio))) {
            throw new RegraNegocioException("Não é possível agendar em um horário que já passou.");
        }
    }
}

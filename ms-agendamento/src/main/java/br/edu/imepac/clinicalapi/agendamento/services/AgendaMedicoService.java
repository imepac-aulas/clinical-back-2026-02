package br.edu.imepac.clinicalapi.agendamento.services;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.BloqueioAgendaRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.HorariosLivresResponse;
import br.edu.imepac.clinicalapi.agendamento.entities.AgendaMedico;
import br.edu.imepac.clinicalapi.agendamento.entities.BloqueioAgenda;
import br.edu.imepac.clinicalapi.agendamento.entities.ItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.exceptions.ConflitoAgendaException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.integracao.ValidadorReferencias;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.HorarioAtendimentoAdm;
import br.edu.imepac.clinicalapi.agendamento.mapper.AgendaMedicoMapper;
import br.edu.imepac.clinicalapi.agendamento.repositories.AgendaMedicoRepository;
import br.edu.imepac.clinicalapi.agendamento.repositories.ItemAgendamentoRepository;
import br.edu.imepac.clinicalapi.agendamento.validation.ValidadorAgenda;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// agenda do médico no agendamento: liga/desliga e bloqueios (férias, congresso...).
// os horários de atendimento (dia da semana, hora, sala) são cadastrados no ms-administrativo
@Service
public class AgendaMedicoService {

    private static final Logger log = LoggerFactory.getLogger(AgendaMedicoService.class);

    private final AgendaMedicoRepository agendaRepository;
    private final ItemAgendamentoRepository itemRepository;
    private final AgendaMedicoMapper mapper;
    private final ValidadorReferencias validadorReferencias;
    private final ValidadorAgenda validadorAgenda;
    private final Clock relogio;

    public AgendaMedicoService(AgendaMedicoRepository agendaRepository,
                               ItemAgendamentoRepository itemRepository,
                               AgendaMedicoMapper mapper,
                               ValidadorReferencias validadorReferencias,
                               ValidadorAgenda validadorAgenda,
                               Clock relogio) {
        this.agendaRepository = agendaRepository;
        this.itemRepository = itemRepository;
        this.mapper = mapper;
        this.validadorReferencias = validadorReferencias;
        this.validadorAgenda = validadorAgenda;
        this.relogio = relogio;
    }

    // cria a agenda do médico (um médico, uma agenda). o médico precisa existir e estar ativo no ms-administrativo
    @Transactional
    public AgendaMedicoResponse criar(AgendaMedicoRequest request) {
        if (agendaRepository.existsByMedicoId(request.medicoId())) {
            throw new ConflitoAgendaException("O médico " + request.medicoId() + " já possui agenda cadastrada.");
        }
        validadorReferencias.exigirMedico(request.medicoId());
        AgendaMedico agenda = new AgendaMedico();
        agenda.setMedicoId(request.medicoId());
        agenda.setAtivo(request.ativo() == null ? Boolean.TRUE : request.ativo());
        return mapper.toResponse(agendaRepository.save(agenda));
    }

    @Transactional(readOnly = true)
    public List<AgendaMedicoResponse> listar() {
        return agendaRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AgendaMedicoResponse buscarPorId(Long id) {
        return mapper.toResponse(buscar(id));
    }

    @Transactional(readOnly = true)
    public AgendaMedicoResponse buscarPorMedico(Long medicoId) {
        AgendaMedico agenda = agendaRepository.findByMedicoId(medicoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Nenhuma agenda encontrada para o médico " + medicoId + "."));
        return mapper.toResponse(agenda);
    }

    // divide cada horário de atendimento do dia (vindo do ms-administrativo) em horários do tamanho pedido
    // (ex.: 30 min) e tira os que já passaram, os que caem num bloqueio e os que batem com um atendimento
    // não cancelado. é o que a recepção usa pra mostrar ao paciente os horários que ainda dá pra marcar
    @Transactional(readOnly = true)
    public HorariosLivresResponse horariosLivres(Long medicoId, LocalDate data, int duracaoMinutos) {
        if (duracaoMinutos < 5 || duracaoMinutos > 480) {
            throw new RegraNegocioException("A duração deve ficar entre 5 e 480 minutos.");
        }
        AgendaMedico agenda = agendaRepository.findByMedicoId(medicoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Nenhuma agenda encontrada para o médico " + medicoId + "."));
        if (!Boolean.TRUE.equals(agenda.getAtivo())) {
            return new HorariosLivresResponse(medicoId, data, duracaoMinutos, false, List.of());
        }

        LocalDateTime agora = LocalDateTime.now(relogio);
        List<ItemAgendamento> ocupados = itemRepository.buscarOcupados(medicoId,
                data.atStartOfDay(), data.plusDays(1).atStartOfDay(), StatusItemAgendamento.CANCELADO);

        // chave = início: se dois horários do ms-administrativo se cruzarem, o mesmo horário livre não sai duas vezes
        // (fica a sala do primeiro). TreeMap deixa a lista em ordem de início
        Map<LocalDateTime, HorariosLivresResponse.Horario> livres = new TreeMap<>();
        for (HorarioAtendimentoAdm atendimento : validadorAgenda.horariosDeAtendimento(medicoId, data)) {
            LocalDateTime inicio = data.atTime(atendimento.horaInicial());
            LocalDateTime limite = data.atTime(atendimento.horaFinal());
            while (!inicio.plusMinutes(duracaoMinutos).isAfter(limite)) {
                LocalDateTime fim = inicio.plusMinutes(duracaoMinutos);
                if (!inicio.isBefore(agora) && estaLivre(agenda, ocupados, inicio, fim)) {
                    livres.putIfAbsent(inicio, new HorariosLivresResponse.Horario(inicio, fim, atendimento.salaId()));
                }
                inicio = fim;
            }
        }
        return new HorariosLivresResponse(medicoId, data, duracaoMinutos, true, List.copyOf(livres.values()));
    }

    private boolean estaLivre(AgendaMedico agenda, List<ItemAgendamento> ocupados,
                              LocalDateTime inicio, LocalDateTime fim) {
        boolean bloqueado = agenda.getBloqueios().stream()
                .anyMatch(b -> b.getInicio().isBefore(fim) && b.getFim().isAfter(inicio));
        boolean ocupado = ocupados.stream()
                .anyMatch(i -> i.getInicio().isBefore(fim) && i.getFim().isAfter(inicio));
        return !bloqueado && !ocupado;
    }

    @Transactional
    public AgendaMedicoResponse alterarAtivo(Long id, boolean ativo) {
        AgendaMedico agenda = buscar(id);
        agenda.setAtivo(ativo);
        agendaRepository.flush();
        return mapper.toResponse(agenda);
    }

    // chamado pelo evento medico.inativado / medico.removido do ms-administrativo (RabbitMQ).
    // desativa a agenda pra ninguém mais marcar com esse médico. os atendimentos já marcados continuam
    // e aparecem no log, pra recepção cancelar ou reagendar. devolve false se não havia o que mudar
    @Transactional
    public boolean desativarPorMedico(Long medicoId, String motivo) {
        AgendaMedico agenda = agendaRepository.findByMedicoId(medicoId).orElse(null);
        if (agenda == null || !Boolean.TRUE.equals(agenda.getAtivo())) {
            return false;
        }
        agenda.setAtivo(false);
        agendaRepository.flush();

        LocalDateTime agora = LocalDateTime.now(relogio);
        long futuros = itemRepository.contarConflitos(medicoId, agora, agora.plusYears(10),
                ValidadorAgenda.SEM_ITEM, StatusItemAgendamento.CANCELADO);
        log.warn("Agenda do médico {} desativada ({}). Atendimentos futuros que precisam ser revistos: {}",
                medicoId, motivo, futuros);
        return true;
    }

    @Transactional
    public AgendaMedicoResponse adicionarBloqueio(Long agendaId, BloqueioAgendaRequest request) {
        // trava a agenda pra ninguém marcar atendimento nesse período enquanto o bloqueio é criado
        AgendaMedico agenda = agendaRepository.buscarParaAtualizar(agendaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agenda " + agendaId + " não encontrada."));

        if (!request.fim().isAfter(request.inicio())) {
            throw new RegraNegocioException("O fim do bloqueio deve ser depois do início.");
        }
        // não deixa bloquear um período que ainda tem atendimento marcado
        long atendimentosNoPeriodo = itemRepository.contarConflitos(
                agenda.getMedicoId(), request.inicio(), request.fim(),
                ValidadorAgenda.SEM_ITEM, StatusItemAgendamento.CANCELADO);
        if (atendimentosNoPeriodo > 0) {
            throw new ConflitoAgendaException("Existem atendimentos agendados nesse período. "
                    + "Cancele ou reagende antes de bloquear a agenda.");
        }

        BloqueioAgenda bloqueio = new BloqueioAgenda();
        bloqueio.setInicio(request.inicio());
        bloqueio.setFim(request.fim());
        bloqueio.setMotivo(request.motivo());
        agenda.adicionarBloqueio(bloqueio);

        agendaRepository.flush();
        return mapper.toResponse(agenda);
    }

    @Transactional
    public void removerBloqueio(Long agendaId, Long bloqueioId) {
        AgendaMedico agenda = buscar(agendaId);
        boolean removido = agenda.getBloqueios().removeIf(b -> b.getId().equals(bloqueioId));
        if (!removido) {
            throw new RecursoNaoEncontradoException("Bloqueio " + bloqueioId + " não encontrado nesta agenda.");
        }
        agendaRepository.flush();
    }

    private AgendaMedico buscar(Long id) {
        return agendaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agenda " + id + " não encontrada."));
    }
}

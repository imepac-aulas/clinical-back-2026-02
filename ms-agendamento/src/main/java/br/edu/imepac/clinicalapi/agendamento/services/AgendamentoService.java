package br.edu.imepac.clinicalapi.agendamento.services;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoAtualizacaoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.CancelamentoItemRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.HistoricoAgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoDetalheResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.MudancaStatusRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.ReagendamentoItemRequest;
import br.edu.imepac.clinicalapi.agendamento.entities.Agendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.HistoricoAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.ItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.integracao.ValidadorReferencias;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.HorarioAtendimentoAdm;
import br.edu.imepac.clinicalapi.agendamento.mapper.AgendamentoMapper;
import br.edu.imepac.clinicalapi.agendamento.repositories.AgendamentoRepository;
import br.edu.imepac.clinicalapi.agendamento.repositories.ItemAgendamentoRepository;
import br.edu.imepac.clinicalapi.agendamento.validation.TransicaoDeStatus;
import br.edu.imepac.clinicalapi.agendamento.validation.ValidadorAgenda;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgendamentoService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int TAMANHO_MAXIMO_MOTIVO = 500;

    private final AgendamentoRepository agendamentoRepository;
    private final ItemAgendamentoRepository itemRepository;
    private final ValidadorAgenda validadorAgenda;
    private final PrecoService precoService;
    private final AgendamentoMapper mapper;
    private final ValidadorReferencias validadorReferencias;
    private final Clock relogio;

    public AgendamentoService(AgendamentoRepository agendamentoRepository,
                              ItemAgendamentoRepository itemRepository,
                              ValidadorAgenda validadorAgenda,
                              PrecoService precoService,
                              AgendamentoMapper mapper,
                              ValidadorReferencias validadorReferencias,
                              Clock relogio) {
        this.agendamentoRepository = agendamentoRepository;
        this.itemRepository = itemRepository;
        this.validadorAgenda = validadorAgenda;
        this.precoService = precoService;
        this.mapper = mapper;
        this.validadorReferencias = validadorReferencias;
        this.relogio = relogio;
    }

    // cria o agendamento com os itens. a ordem importa:
    // 1. regras que só olham as datas (sem rede, sem banco)
    // 2. cadastros e horários de atendimento no ms-administrativo, ANTES de travar as agendas,
    //    pra não segurar a trava do banco enquanto espera a rede
    // 3. trava a agenda dos médicos e confere bloqueios e conflitos no banco (ValidadorAgenda)
    // 4. calcula o preço se o item vier com composicaoPreco (PrecoService)
    @Transactional
    public AgendamentoResponse criar(AgendamentoRequest request) {
        List<ItemAgendamentoRequest> itens = request.itens();
        itens.forEach(item -> validadorAgenda.validarIntervalo(item.inicio(), item.fim()));
        validarConflitosEntreItens(itens);

        String carteirinha = conferirReferencias(request);
        Map<MedicoNoDia, List<HorarioAtendimentoAdm>> horarios = buscarHorariosDeAtendimento(itens);

        validadorAgenda.travarAgendas(itens.stream().map(ItemAgendamentoRequest::medicoId).toList());

        Agendamento agendamento = new Agendamento();
        agendamento.setPacienteId(request.pacienteId());
        agendamento.setAtendenteId(request.atendenteId());
        agendamento.setConvenioId(request.convenioId());
        agendamento.setNumeroCarteirinha(carteirinha);
        agendamento.setObservacoes(request.observacoes());
        agendamento.setCriadoEm(LocalDateTime.now(relogio));
        agendamento.setStatus(StatusAgendamento.AGENDADO);

        for (ItemAgendamentoRequest itemRequest : itens) {
            HorarioAtendimentoAdm encaixe = validadorAgenda.validarHorario(itemRequest.medicoId(),
                    itemRequest.inicio(), itemRequest.fim(), ValidadorAgenda.SEM_ITEM,
                    horarios.get(MedicoNoDia.de(itemRequest.medicoId(), itemRequest.inicio())));

            ItemAgendamento item = new ItemAgendamento();
            item.setMedicoId(itemRequest.medicoId());
            item.setProcedimentoId(itemRequest.procedimentoId());
            item.setInicio(itemRequest.inicio());
            item.setFim(itemRequest.fim());
            item.setSalaId(encaixe.salaId());
            item.setStatus(StatusItemAgendamento.AGENDADO);
            if (itemRequest.composicaoPreco() != null) {
                item.setComposicaoPreco(precoService.calcular(itemRequest.composicaoPreco()));
            }
            agendamento.adicionarItem(item);
        }

        registrarHistorico(agendamento, null, StatusAgendamento.AGENDADO,
                request.atendenteId(), "Agendamento criado.");

        return mapper.toResponse(agendamentoRepository.save(agendamento));
    }

    // confere no ms-administrativo paciente, médicos, procedimentos (e se o médico atende a especialidade),
    // insumos e convênio. devolve o número da carteirinha que vai ser gravado
    private String conferirReferencias(AgendamentoRequest request) {
        List<ItemAgendamentoRequest> itens = request.itens();
        validadorReferencias.exigirPaciente(request.pacienteId());
        validadorReferencias.exigirMedicos(itens.stream().map(ItemAgendamentoRequest::medicoId).toList());
        new LinkedHashSet<>(itens.stream().map(ProcedimentoDoMedico::de).toList())
                .forEach(par -> validadorReferencias.exigirProcedimento(par.procedimentoId(), par.medicoId()));
        validadorReferencias.exigirInsumos(itens.stream()
                .map(ItemAgendamentoRequest::composicaoPreco)
                .filter(Objects::nonNull)
                .filter(preco -> preco.insumos() != null)
                .flatMap(preco -> preco.insumos().stream())
                .map(insumo -> insumo.insumoId())
                .toList());

        if (request.convenioId() == null) {
            return request.numeroCarteirinha();
        }
        String carteirinha = validadorReferencias.exigirConvenioVigente(request.pacienteId(), request.convenioId(),
                request.numeroCarteirinha(), itens.stream().map(item -> item.inicio().toLocalDate()).toList());
        if (isBlank(carteirinha)) {
            throw new RegraNegocioException("Informe o número da carteirinha quando houver convênio.");
        }
        return carteirinha;
    }

    // um GET no ms-administrativo por médico e dia (dois itens do mesmo médico no mesmo dia usam a mesma resposta)
    private Map<MedicoNoDia, List<HorarioAtendimentoAdm>> buscarHorariosDeAtendimento(List<ItemAgendamentoRequest> itens) {
        Map<MedicoNoDia, List<HorarioAtendimentoAdm>> horarios = new LinkedHashMap<>();
        for (ItemAgendamentoRequest item : itens) {
            MedicoNoDia chave = MedicoNoDia.de(item.medicoId(), item.inicio());
            if (!horarios.containsKey(chave)) {
                horarios.put(chave, validadorAgenda.horariosDeAtendimento(chave.medicoId(), chave.data()));
            }
        }
        return horarios;
    }

    // dois itens do mesmo médico, na mesma requisição, não podem se chocar
    private void validarConflitosEntreItens(List<ItemAgendamentoRequest> itens) {
        for (int i = 0; i < itens.size(); i++) {
            for (int j = i + 1; j < itens.size(); j++) {
                ItemAgendamentoRequest a = itens.get(i);
                ItemAgendamentoRequest b = itens.get(j);
                boolean mesmoMedico = a.medicoId().equals(b.medicoId());
                boolean sobrepoe = a.inicio().isBefore(b.fim()) && a.fim().isAfter(b.inicio());
                if (mesmoMedico && sobrepoe) {
                    throw new RegraNegocioException("Os itens " + (i + 1) + " e " + (j + 1)
                            + " são do mesmo médico e têm horários que se sobrepõem.");
                }
            }
        }
    }

    @Transactional(readOnly = true)
    public AgendamentoResponse buscarPorId(Long id) {
        return mapper.toResponse(buscar(id));
    }

    // rota pensada pro atendimento e pro financeiro, que guardam só o id do item
    @Transactional(readOnly = true)
    public ItemAgendamentoDetalheResponse buscarItemPorId(Long itemId) {
        ItemAgendamento item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item " + itemId + " não encontrado."));
        return mapper.toItemDetalheResponse(item);
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listar(Long pacienteId, Long medicoId, StatusAgendamento status) {
        // o banco resolve um dos filtros e os outros são aplicados em memória
        List<Agendamento> base;
        if (medicoId != null) {
            base = agendamentoRepository.buscarPorMedico(medicoId);
        } else if (pacienteId != null) {
            base = agendamentoRepository.findByPacienteIdOrderByCriadoEmDesc(pacienteId);
        } else if (status != null) {
            base = agendamentoRepository.findByStatusOrderByCriadoEmDesc(status);
        } else {
            base = agendamentoRepository.findAllByOrderByCriadoEmDesc();
        }
        return base.stream()
                .filter(a -> pacienteId == null || a.getPacienteId().equals(pacienteId))
                .filter(a -> status == null || a.getStatus() == status)
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HistoricoAgendamentoResponse> historico(Long id) {
        return buscar(id).getHistorico().stream()
                .sorted(Comparator.comparing(HistoricoAgendamento::getDataHora))
                .map(mapper::toHistoricoResponse)
                .toList();
    }

    @Transactional
    public AgendamentoResponse atualizar(Long id, AgendamentoAtualizacaoRequest request) {
        Agendamento agendamento = buscar(id);
        exigirAberto(agendamento);
        String carteirinha = request.numeroCarteirinha();
        // só vai ao ms-administrativo se o convênio ou a carteirinha mudaram (ou se a carteirinha veio vazia)
        if (request.convenioId() != null && convenioOuCarteirinhaMudou(agendamento, request)) {
            carteirinha = validadorReferencias.exigirConvenioVigente(agendamento.getPacienteId(),
                    request.convenioId(), request.numeroCarteirinha(), datasDosItensAtivos(agendamento));
            if (isBlank(carteirinha)) {
                throw new RegraNegocioException("Informe o número da carteirinha quando houver convênio.");
            }
        }
        agendamento.setConvenioId(request.convenioId());
        agendamento.setNumeroCarteirinha(carteirinha);
        agendamento.setObservacoes(request.observacoes());
        agendamentoRepository.flush();
        return mapper.toResponse(agendamento);
    }

    private boolean convenioOuCarteirinhaMudou(Agendamento agendamento, AgendamentoAtualizacaoRequest request) {
        if (!request.convenioId().equals(agendamento.getConvenioId()) || isBlank(request.numeroCarteirinha())) {
            return true;
        }
        return !request.numeroCarteirinha().trim().equals(agendamento.getNumeroCarteirinha());
    }

    private List<LocalDate> datasDosItensAtivos(Agendamento agendamento) {
        List<LocalDate> datas = agendamento.getItens().stream()
                .filter(item -> TransicaoDeStatus.itemAtivo(item.getStatus()))
                .map(item -> item.getInicio().toLocalDate())
                .toList();
        return datas.isEmpty() ? List.of(LocalDate.now(relogio)) : datas;
    }

    // confirma, cancela, marca realizado ou faltou. toda mudança vira um registro no histórico
    @Transactional
    public AgendamentoResponse alterarStatus(Long id, MudancaStatusRequest request) {
        Agendamento agendamento = buscar(id);
        StatusAgendamento anterior = agendamento.getStatus();
        StatusAgendamento novo = request.novoStatus();

        if (anterior == novo) {
            throw new RegraNegocioException("O agendamento já está com o status " + novo + ".");
        }
        if (!TransicaoDeStatus.permitida(anterior, novo)) {
            throw new RegraNegocioException("Não é possível mudar o status de " + anterior + " para " + novo + ".");
        }
        if (novo == StatusAgendamento.CANCELADO && isBlank(request.motivo())) {
            throw new RegraNegocioException("Informe o motivo para cancelar o agendamento.");
        }

        agendamento.setStatus(novo);
        propagarParaItens(agendamento, novo);
        registrarHistorico(agendamento, anterior, novo, request.responsavelId(), request.motivo());

        agendamentoRepository.flush();
        return mapper.toResponse(agendamento);
    }

    // os itens ainda ativos acompanham o novo status. item já cancelado, realizado ou faltou não muda
    private void propagarParaItens(Agendamento agendamento, StatusAgendamento novo) {
        StatusItemAgendamento statusItem = StatusItemAgendamento.valueOf(novo.name());
        for (ItemAgendamento item : agendamento.getItens()) {
            if (TransicaoDeStatus.itemAtivo(item.getStatus())) {
                item.setStatus(statusItem);
            }
        }
    }

    // cancela só um item. se não sobrar nenhum item ativo, o agendamento inteiro vira CANCELADO
    @Transactional
    public AgendamentoResponse cancelarItem(Long agendamentoId, Long itemId, CancelamentoItemRequest request) {
        Agendamento agendamento = buscar(agendamentoId);
        exigirAberto(agendamento);
        ItemAgendamento item = buscarItem(agendamento, itemId);
        exigirItemAtivo(item);

        item.setStatus(StatusItemAgendamento.CANCELADO);
        StatusAgendamento statusAtual = agendamento.getStatus();
        registrarHistorico(agendamento, statusAtual, statusAtual, request.responsavelId(),
                "Item " + itemId + " cancelado: " + request.motivo());

        boolean todosCancelados = agendamento.getItens().stream()
                .allMatch(i -> i.getStatus() == StatusItemAgendamento.CANCELADO);
        if (todosCancelados) {
            agendamento.setStatus(StatusAgendamento.CANCELADO);
            registrarHistorico(agendamento, statusAtual, StatusAgendamento.CANCELADO,
                    request.responsavelId(), "Todos os itens foram cancelados.");
        }

        agendamentoRepository.flush();
        return mapper.toResponse(agendamento);
    }

    // troca o horário de um item. o próprio item é ignorado na checagem de conflito,
    // senão não daria pra mexer só alguns minutos no horário dele
    @Transactional
    public AgendamentoResponse reagendarItem(Long agendamentoId, Long itemId, ReagendamentoItemRequest request) {
        Agendamento agendamento = buscar(agendamentoId);
        exigirAberto(agendamento);
        ItemAgendamento item = buscarItem(agendamento, itemId);
        exigirItemAtivo(item);

        validadorAgenda.validarIntervalo(request.inicio(), request.fim());
        LocalDate novoDia = request.inicio().toLocalDate();
        // mudou de dia: o convênio do paciente precisa estar vigente também no dia novo
        if (agendamento.getConvenioId() != null && !novoDia.equals(item.getInicio().toLocalDate())) {
            validadorReferencias.exigirConvenioVigente(agendamento.getPacienteId(), agendamento.getConvenioId(),
                    agendamento.getNumeroCarteirinha(), List.of(novoDia));
        }
        List<HorarioAtendimentoAdm> horarios = validadorAgenda.horariosDeAtendimento(item.getMedicoId(), novoDia);

        validadorAgenda.travarAgendas(List.of(item.getMedicoId()));
        HorarioAtendimentoAdm encaixe = validadorAgenda.validarHorario(item.getMedicoId(), request.inicio(),
                request.fim(), item.getId(), horarios);

        String de = item.getInicio().format(FORMATO) + " a " + item.getFim().format(FORMATO);
        String para = request.inicio().format(FORMATO) + " a " + request.fim().format(FORMATO);
        item.setInicio(request.inicio());
        item.setFim(request.fim());
        item.setSalaId(encaixe.salaId());

        String motivo = "Item " + itemId + " reagendado de " + de + " para " + para + ".";
        if (!isBlank(request.motivo())) {
            motivo = motivo + " Motivo: " + request.motivo();
        }
        StatusAgendamento statusAtual = agendamento.getStatus();
        registrarHistorico(agendamento, statusAtual, statusAtual, request.responsavelId(), motivo);

        agendamentoRepository.flush();
        return mapper.toResponse(agendamento);
    }

    private Agendamento buscar(Long id) {
        return agendamentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento " + id + " não encontrado."));
    }

    private ItemAgendamento buscarItem(Agendamento agendamento, Long itemId) {
        return agendamento.getItens().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Item " + itemId + " não encontrado neste agendamento."));
    }

    private void exigirAberto(Agendamento agendamento) {
        if (!TransicaoDeStatus.agendamentoAberto(agendamento.getStatus())) {
            throw new RegraNegocioException("O agendamento está " + agendamento.getStatus()
                    + " e não pode mais ser alterado.");
        }
    }

    private void exigirItemAtivo(ItemAgendamento item) {
        if (!TransicaoDeStatus.itemAtivo(item.getStatus())) {
            throw new RegraNegocioException("O item está " + item.getStatus()
                    + "; só itens AGENDADO ou CONFIRMADO podem ser alterados.");
        }
    }

    // grava quem fez, quando e por quê
    private void registrarHistorico(Agendamento agendamento, StatusAgendamento anterior, StatusAgendamento novo,
                                    Long responsavelId, String motivo) {
        HistoricoAgendamento registro = new HistoricoAgendamento();
        registro.setResponsavelId(responsavelId);
        registro.setDataHora(LocalDateTime.now(relogio));
        registro.setStatusAnterior(anterior);
        registro.setStatusNovo(novo);
        registro.setMotivo(limitar(motivo));
        agendamento.adicionarHistorico(registro);
    }

    private String limitar(String texto) {
        if (texto == null || texto.length() <= TAMANHO_MAXIMO_MOTIVO) {
            return texto;
        }
        return texto.substring(0, TAMANHO_MAXIMO_MOTIVO - 3) + "...";
    }

    private boolean isBlank(String texto) {
        return texto == null || texto.isBlank();
    }

    private record MedicoNoDia(Long medicoId, LocalDate data) {
        static MedicoNoDia de(Long medicoId, LocalDateTime inicio) {
            return new MedicoNoDia(medicoId, inicio.toLocalDate());
        }
    }

    private record ProcedimentoDoMedico(Long procedimentoId, Long medicoId) {
        static ProcedimentoDoMedico de(ItemAgendamentoRequest item) {
            return new ProcedimentoDoMedico(item.procedimentoId(), item.medicoId());
        }
    }
}

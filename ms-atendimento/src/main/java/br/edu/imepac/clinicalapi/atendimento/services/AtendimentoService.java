package br.edu.imepac.clinicalapi.atendimento.services;

import br.edu.imepac.clinicalapi.atendimento.clients.AdministrativoClient;
import br.edu.imepac.clinicalapi.atendimento.clients.AgendamentoClient;
import br.edu.imepac.clinicalapi.atendimento.clients.FinanceiroClient;
import br.edu.imepac.clinicalapi.atendimento.dto.AtendimentoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.AtendimentoResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.AtendimentoUpdateRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.EncerrarAtendimentoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.AtendimentoFinalizadoDTO;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.ConsumoFaturavelDTO;
import br.edu.imepac.clinicalapi.atendimento.repositories.ConsumoInsumoRepository;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.ItemAgendamentoResumoDTO;
import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.Prontuario;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusAtendimento;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.atendimento.mapper.AtendimentoMapper;
import br.edu.imepac.clinicalapi.atendimento.repositories.AtendimentoRepository;
import br.edu.imepac.clinicalapi.atendimento.validation.AtendimentoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AtendimentoService {

    private final AtendimentoRepository atendimentoRepository;
    private final ProntuarioService prontuarioService;
    private final AtendimentoMapper mapper;
    private final AtendimentoValidator validator;
    private final AdministrativoClient administrativo;
    private final AgendamentoClient agendamento;
    private final FinanceiroClient financeiro;
    private final ConsumoInsumoRepository consumoRepository;

    @Transactional
    public AtendimentoResponse iniciar(AtendimentoRequest req) {
        Prontuario prontuario = prontuarioService.buscarEntidade(req.prontuarioId());

        if (req.itemAgendamentoId() != null && atendimentoRepository.existsByItemAgendamentoId(req.itemAgendamentoId())) {
            throw new RegraNegocioException("Já existe um atendimento para o item de agendamento " + req.itemAgendamentoId());
        }

        administrativo.exigirMedico(req.medicoId());
        administrativo.exigirProcedimento(req.procedimentoId());
        if (req.itemAgendamentoId() != null) {
            ItemAgendamentoResumoDTO item = agendamento.conferirItem(req.itemAgendamentoId());
            if (item != null) {
                if (!prontuario.getPacienteId().equals(item.pacienteId())) {
                    throw new RegraNegocioException("O item de agendamento pertence a outro paciente");
                }
                if ("CANCELADO".equals(item.status())) {
                    throw new RegraNegocioException("O item de agendamento está cancelado");
                }
            }
        }
        Atendimento a = mapper.toEntity(req);
        a.setProntuario(prontuario);
        a.setPacienteId(prontuario.getPacienteId());
        a.setStatus(StatusAtendimento.EM_ANDAMENTO);
        if (a.getInicio() == null) {
            a.setInicio(LocalDateTime.now());
        }
        return mapper.toResponse(atendimentoRepository.save(a));
    }

    @Transactional(readOnly = true)
    public Page<AtendimentoResponse> listar(Long pacienteId, Long medicoId, UUID prontuarioId,
                                            StatusAtendimento status, Pageable pageable) {
        Specification<Atendimento> spec = Specification.where(null);
        if (pacienteId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("pacienteId"), pacienteId));
        }
        if (medicoId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("medicoId"), medicoId));
        }
        if (prontuarioId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("prontuario").get("id"), prontuarioId));
        }
        if (status != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        return atendimentoRepository.findAll(spec, pageable).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public AtendimentoResponse buscar(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public AtendimentoResponse atualizar(UUID id, AtendimentoUpdateRequest req) {
        Atendimento a = buscarEntidade(id);
        validator.exigirEmAndamento(a);
        if (req.procedimentoId() != null) {
            administrativo.exigirProcedimento(req.procedimentoId());
            a.setProcedimentoId(req.procedimentoId());
        }
        if (req.tipo() != null) a.setTipo(req.tipo());
        if (req.queixaPrincipal() != null) a.setQueixaPrincipal(req.queixaPrincipal());
        if (req.observacoes() != null) a.setObservacoes(req.observacoes());
        return mapper.toResponse(a);
    }

    @Transactional
    public AtendimentoResponse finalizar(UUID id, EncerrarAtendimentoRequest req) {
        return encerrar(id, req, StatusAtendimento.FINALIZADO);
    }

    @Transactional
    public AtendimentoResponse cancelar(UUID id, EncerrarAtendimentoRequest req) {
        return encerrar(id, req, StatusAtendimento.CANCELADO);
    }

    private AtendimentoResponse encerrar(UUID id, EncerrarAtendimentoRequest req, StatusAtendimento novoStatus) {
        Atendimento a = buscarEntidade(id);
        validator.exigirEmAndamento(a);

        LocalDateTime fim = (req != null && req.fim() != null) ? req.fim() : LocalDateTime.now();
        validator.validarPeriodo(a.getInicio(), fim);

        a.setFim(fim);
        a.setStatus(novoStatus);
        if (req != null && req.observacoes() != null) {
            a.setObservacoes(req.observacoes());
        }
        if (novoStatus == StatusAtendimento.FINALIZADO) {
            avisarFinalizacao(a);
        }
        return mapper.toResponse(a);
    }

    private void avisarFinalizacao(Atendimento a) {
        AtendimentoFinalizadoDTO dados = new AtendimentoFinalizadoDTO(a.getId(), a.getItemAgendamentoId(),
                a.getPacienteId(), a.getMedicoId(), a.getProcedimentoId(), a.getInicio(), a.getFim());
        List<ConsumoFaturavelDTO> consumos = consumoRepository.findByAtendimentoIdOrderByRegistradoEmAsc(a.getId())
                .stream().map(c -> new ConsumoFaturavelDTO(c.getInsumoId(), c.getQuantidade())).toList();
        Runnable avisos = () -> {
            agendamento.marcarRealizado(dados.itemAgendamentoId(), dados.medicoId());
            financeiro.faturar(dados, consumos);
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    avisos.run();
                }
            });
        } else {
            avisos.run();
        }
    }

    Atendimento buscarEntidade(UUID id) {
        return atendimentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atendimento", id));
    }
}

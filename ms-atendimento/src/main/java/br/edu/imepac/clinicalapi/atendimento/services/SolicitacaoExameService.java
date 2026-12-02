package br.edu.imepac.clinicalapi.atendimento.services;

import br.edu.imepac.clinicalapi.atendimento.clients.AdministrativoClient;
import br.edu.imepac.clinicalapi.atendimento.dto.SolicitacaoExameRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.SolicitacaoExameResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.Diagnostico;
import br.edu.imepac.clinicalapi.atendimento.entities.SolicitacaoExame;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.atendimento.mapper.SolicitacaoExameMapper;
import br.edu.imepac.clinicalapi.atendimento.repositories.SolicitacaoExameRepository;
import br.edu.imepac.clinicalapi.atendimento.validation.AtendimentoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SolicitacaoExameService {

    private final SolicitacaoExameRepository repository;
    private final AtendimentoService atendimentoService;
    private final DiagnosticoService diagnosticoService;
    private final AtendimentoValidator validator;
    private final SolicitacaoExameMapper mapper;
    private final AdministrativoClient administrativo;

    @Transactional
    public SolicitacaoExameResponse criar(UUID atendimentoId, SolicitacaoExameRequest req) {
        Atendimento atendimento = atendimentoService.buscarEntidade(atendimentoId);
        validator.exigirEmAndamento(atendimento);

        SolicitacaoExame s = new SolicitacaoExame();
        s.setAtendimento(atendimento);
        preencher(s, req);
        return mapper.toResponse(repository.save(s));
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoExameResponse> listarPorAtendimento(UUID atendimentoId) {
        atendimentoService.buscarEntidade(atendimentoId);
        return repository.findByAtendimentoIdOrderBySolicitadaEmAsc(atendimentoId).stream()
                .map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SolicitacaoExameResponse buscar(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    /** Substitui diagnóstico de origem, indicação clínica e itens. */
    @Transactional
    public SolicitacaoExameResponse atualizar(UUID id, SolicitacaoExameRequest req) {
        SolicitacaoExame s = buscarEntidade(id);
        validator.exigirEmAndamento(s.getAtendimento());
        s.getItens().clear();
        preencher(s, req);
        return mapper.toResponse(repository.saveAndFlush(s));
    }

    @Transactional
    public void excluir(UUID id) {
        SolicitacaoExame s = buscarEntidade(id);
        validator.exigirEmAndamento(s.getAtendimento());
        repository.delete(s);
    }

    private void preencher(SolicitacaoExame s, SolicitacaoExameRequest req) {
        Diagnostico diagnostico = null;
        if (req.diagnosticoId() != null) {
            diagnostico = diagnosticoService.buscarEntidade(req.diagnosticoId());
            if (!diagnostico.getPacienteId().equals(s.getAtendimento().getPacienteId())) {
                throw new RegraNegocioException("O diagnóstico informado pertence a outro paciente");
            }
        }
        req.itens().stream().map(i -> i.procedimentoId()).distinct().forEach(administrativo::exigirProcedimento);
        s.setDiagnostico(diagnostico);
        s.setIndicacaoClinica(req.indicacaoClinica());
        req.itens().forEach(i -> s.adicionarItem(mapper.toItem(i)));
    }

    private SolicitacaoExame buscarEntidade(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação de exame", id));
    }
}

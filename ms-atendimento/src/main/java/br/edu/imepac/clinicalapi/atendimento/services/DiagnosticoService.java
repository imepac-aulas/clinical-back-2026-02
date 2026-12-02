package br.edu.imepac.clinicalapi.atendimento.services;

import br.edu.imepac.clinicalapi.atendimento.clients.AdministrativoClient;
import br.edu.imepac.clinicalapi.atendimento.dto.DiagnosticoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.DiagnosticoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.Diagnostico;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.atendimento.mapper.DiagnosticoMapper;
import br.edu.imepac.clinicalapi.atendimento.repositories.DiagnosticoRepository;
import br.edu.imepac.clinicalapi.atendimento.validation.AtendimentoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DiagnosticoService {

    private final DiagnosticoRepository repository;
    private final AtendimentoService atendimentoService;
    private final AtendimentoValidator validator;
    private final DiagnosticoMapper mapper;
    private final AdministrativoClient administrativo;

    @Transactional
    public DiagnosticoResponse criar(UUID atendimentoId, DiagnosticoRequest req) {
        Atendimento atendimento = atendimentoService.buscarEntidade(atendimentoId);
        validator.exigirEmAndamento(atendimento);

        Diagnostico d = new Diagnostico();
        d.setAtendimento(atendimento);
        d.setPacienteId(atendimento.getPacienteId());
        preencher(d, req, atendimento);
        return mapper.toResponse(repository.save(d));
    }

    @Transactional(readOnly = true)
    public List<DiagnosticoResponse> listarPorAtendimento(UUID atendimentoId) {
        atendimentoService.buscarEntidade(atendimentoId);
        return repository.findByAtendimentoIdOrderByDataDiagnosticoAsc(atendimentoId).stream()
                .map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<DiagnosticoResponse> listarPorPaciente(Long pacienteId) {
        return repository.findByPacienteIdOrderByDataDiagnosticoDesc(pacienteId).stream()
                .map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DiagnosticoResponse buscar(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public DiagnosticoResponse atualizar(UUID id, DiagnosticoRequest req) {
        Diagnostico d = buscarEntidade(id);
        validator.exigirEmAndamento(d.getAtendimento());
        preencher(d, req, d.getAtendimento());
        return mapper.toResponse(d);
    }

    @Transactional
    public void excluir(UUID id) {
        Diagnostico d = buscarEntidade(id);
        validator.exigirEmAndamento(d.getAtendimento());
        repository.delete(d);
    }

    Diagnostico buscarEntidade(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Diagnóstico", id));
    }

    private void preencher(Diagnostico d, DiagnosticoRequest req, Atendimento atendimento) {
        boolean semCid = req.cid10() == null || req.cid10().isBlank();
        boolean semDescricao = req.descricao() == null || req.descricao().isBlank();
        if (semCid && semDescricao) {
            throw new RegraNegocioException("Informe o CID-10 ou a descrição do diagnóstico");
        }
        if (req.medicoId() != null && !req.medicoId().equals(atendimento.getMedicoId())) {
            administrativo.exigirMedico(req.medicoId()); // o médico do atendimento já foi conferido ao iniciar
        }
        d.setMedicoId(req.medicoId() != null ? req.medicoId() : atendimento.getMedicoId());
        d.setCid10(semCid ? null : req.cid10().trim().toUpperCase(Locale.ROOT));
        d.setDescricao(req.descricao());
        d.setGravidade(req.gravidade());
    }
}

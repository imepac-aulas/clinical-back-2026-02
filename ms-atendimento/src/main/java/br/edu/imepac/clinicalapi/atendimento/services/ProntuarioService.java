package br.edu.imepac.clinicalapi.atendimento.services;

import br.edu.imepac.clinicalapi.atendimento.clients.AdministrativoClient;
import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioUpdateRequest;
import br.edu.imepac.clinicalapi.atendimento.entities.Prontuario;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.atendimento.mapper.ProntuarioMapper;
import br.edu.imepac.clinicalapi.atendimento.repositories.AtendimentoRepository;
import br.edu.imepac.clinicalapi.atendimento.repositories.ProntuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProntuarioService {

    private final ProntuarioRepository prontuarioRepository;
    private final AtendimentoRepository atendimentoRepository;
    private final ProntuarioMapper mapper;
    private final AdministrativoClient administrativo;

    @Transactional
    public ProntuarioResponse criar(ProntuarioRequest req) {
        if (prontuarioRepository.existsByPacienteId(req.pacienteId())) {
            throw new RegraNegocioException("Já existe um prontuário para o paciente " + req.pacienteId());
        }
        administrativo.exigirPaciente(req.pacienteId());
        return mapper.toResponse(prontuarioRepository.save(mapper.toEntity(req)));
    }

    @Transactional(readOnly = true)
    public Page<ProntuarioResponse> listar(Pageable pageable) {
        return prontuarioRepository.findAll(pageable).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ProntuarioResponse buscar(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public ProntuarioResponse buscarPorPaciente(Long pacienteId) {
        return prontuarioRepository.findByPacienteId(pacienteId)
                .map(mapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Nenhum prontuário encontrado para o paciente " + pacienteId));
    }

    @Transactional
    public ProntuarioResponse atualizar(UUID id, ProntuarioUpdateRequest req) {
        Prontuario p = buscarEntidade(id);
        mapper.atualizar(p, req);
        return mapper.toResponse(p);
    }

    @Transactional
    public void excluir(UUID id) {
        Prontuario p = buscarEntidade(id);
        if (atendimentoRepository.existsByProntuarioId(id)) {
            throw new RegraNegocioException("Prontuário possui atendimentos e não pode ser excluído");
        }
        prontuarioRepository.delete(p);
    }

    Prontuario buscarEntidade(UUID id) {
        return prontuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Prontuário", id));
    }
}

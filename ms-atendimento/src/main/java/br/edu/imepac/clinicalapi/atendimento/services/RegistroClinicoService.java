package br.edu.imepac.clinicalapi.atendimento.services;

import br.edu.imepac.clinicalapi.atendimento.dto.RegistroClinicoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.RegistroClinicoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.RegistroClinico;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.atendimento.mapper.RegistroClinicoMapper;
import br.edu.imepac.clinicalapi.atendimento.repositories.RegistroClinicoRepository;
import br.edu.imepac.clinicalapi.atendimento.validation.AtendimentoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistroClinicoService {

    private final RegistroClinicoRepository repository;
    private final AtendimentoService atendimentoService;
    private final AtendimentoValidator validator;
    private final RegistroClinicoMapper mapper;

    @Transactional
    public RegistroClinicoResponse criar(UUID atendimentoId, RegistroClinicoRequest req) {
        Atendimento atendimento = atendimentoService.buscarEntidade(atendimentoId);
        validator.exigirEmAndamento(atendimento);
        RegistroClinico r = new RegistroClinico();
        r.setAtendimento(atendimento);
        mapper.preencher(r, req);
        return mapper.toResponse(repository.save(r));
    }

    @Transactional(readOnly = true)
    public List<RegistroClinicoResponse> listarPorAtendimento(UUID atendimentoId) {
        atendimentoService.buscarEntidade(atendimentoId);
        return repository.findByAtendimentoIdOrderByRegistradoEmAsc(atendimentoId).stream()
                .map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RegistroClinicoResponse buscar(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public RegistroClinicoResponse atualizar(UUID id, RegistroClinicoRequest req) {
        RegistroClinico r = buscarEntidade(id);
        validator.exigirEmAndamento(r.getAtendimento());
        mapper.preencher(r, req);
        return mapper.toResponse(r);
    }

    @Transactional
    public void excluir(UUID id) {
        RegistroClinico r = buscarEntidade(id);
        validator.exigirEmAndamento(r.getAtendimento());
        repository.delete(r);
    }

    private RegistroClinico buscarEntidade(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Registro clínico", id));
    }
}

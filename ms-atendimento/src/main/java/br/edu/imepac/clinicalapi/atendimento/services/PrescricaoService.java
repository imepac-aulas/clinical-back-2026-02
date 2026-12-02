package br.edu.imepac.clinicalapi.atendimento.services;

import br.edu.imepac.clinicalapi.atendimento.dto.PrescricaoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.PrescricaoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.Prescricao;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.atendimento.mapper.PrescricaoMapper;
import br.edu.imepac.clinicalapi.atendimento.repositories.PrescricaoRepository;
import br.edu.imepac.clinicalapi.atendimento.validation.AtendimentoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrescricaoService {

    private final PrescricaoRepository repository;
    private final AtendimentoService atendimentoService;
    private final AtendimentoValidator validator;
    private final PrescricaoMapper mapper;

    @Transactional
    public PrescricaoResponse criar(UUID atendimentoId, PrescricaoRequest req) {
        Atendimento atendimento = atendimentoService.buscarEntidade(atendimentoId);
        validator.exigirEmAndamento(atendimento);
        Prescricao p = new Prescricao();
        p.setAtendimento(atendimento);
        p.setOrientacoes(req.orientacoes());
        req.itens().forEach(i -> p.adicionarItem(mapper.toItem(i)));
        return mapper.toResponse(repository.save(p));
    }

    @Transactional(readOnly = true)
    public List<PrescricaoResponse> listarPorAtendimento(UUID atendimentoId) {
        atendimentoService.buscarEntidade(atendimentoId);
        return repository.findByAtendimentoIdOrderByEmitidaEmAsc(atendimentoId).stream()
                .map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PrescricaoResponse buscar(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    /** Substitui orientações e itens da prescrição. */
    @Transactional
    public PrescricaoResponse atualizar(UUID id, PrescricaoRequest req) {
        Prescricao p = buscarEntidade(id);
        validator.exigirEmAndamento(p.getAtendimento());
        p.setOrientacoes(req.orientacoes());
        p.getItens().clear();
        req.itens().forEach(i -> p.adicionarItem(mapper.toItem(i)));
        return mapper.toResponse(repository.saveAndFlush(p));
    }

    @Transactional
    public void excluir(UUID id) {
        Prescricao p = buscarEntidade(id);
        validator.exigirEmAndamento(p.getAtendimento());
        repository.delete(p);
    }

    private Prescricao buscarEntidade(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Prescrição", id));
    }
}

package br.edu.imepac.clinicalapi.atendimento.services;

import br.edu.imepac.clinicalapi.atendimento.clients.EstoqueClient;
import br.edu.imepac.clinicalapi.atendimento.dto.ConsumoInsumoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ConsumoInsumoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.ConsumoInsumo;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.atendimento.mapper.ConsumoInsumoMapper;
import br.edu.imepac.clinicalapi.atendimento.repositories.ConsumoInsumoRepository;
import br.edu.imepac.clinicalapi.atendimento.validation.AtendimentoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Registra o consumo de insumos no atendimento.
 * A baixa no estoque é pedida ao ms-estoque pelo EstoqueClient (só na criação do consumo).
 */
@Service
@RequiredArgsConstructor
public class ConsumoInsumoService {

    private final ConsumoInsumoRepository repository;
    private final AtendimentoService atendimentoService;
    private final AtendimentoValidator validator;
    private final ConsumoInsumoMapper mapper;
    private final EstoqueClient estoque;

    @Transactional
    public ConsumoInsumoResponse criar(UUID atendimentoId, ConsumoInsumoRequest req) {
        Atendimento atendimento = atendimentoService.buscarEntidade(atendimentoId);
        validator.exigirEmAndamento(atendimento);
        ConsumoInsumo c = new ConsumoInsumo();
        c.setAtendimento(atendimento);
        mapper.preencher(c, req);
        ConsumoInsumo salvo = repository.save(c);
        // se o estoque recusar ou cair, a exceção desfaz o consumo
        estoque.darBaixa(salvo.getInsumoId(), salvo.getQuantidade(), atendimentoId);
        return mapper.toResponse(salvo);
    }

    @Transactional(readOnly = true)
    public List<ConsumoInsumoResponse> listarPorAtendimento(UUID atendimentoId) {
        atendimentoService.buscarEntidade(atendimentoId);
        return repository.findByAtendimentoIdOrderByRegistradoEmAsc(atendimentoId).stream()
                .map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ConsumoInsumoResponse buscar(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public ConsumoInsumoResponse atualizar(UUID id, ConsumoInsumoRequest req) {
        ConsumoInsumo c = buscarEntidade(id);
        validator.exigirEmAndamento(c.getAtendimento());
        mapper.preencher(c, req);
        return mapper.toResponse(c);
    }

    @Transactional
    public void excluir(UUID id) {
        ConsumoInsumo c = buscarEntidade(id);
        validator.exigirEmAndamento(c.getAtendimento());
        repository.delete(c);
    }

    private ConsumoInsumo buscarEntidade(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consumo de insumo", id));
    }
}

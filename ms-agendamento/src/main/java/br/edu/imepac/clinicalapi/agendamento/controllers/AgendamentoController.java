package br.edu.imepac.clinicalapi.agendamento.controllers;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoAtualizacaoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.CancelamentoItemRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.HistoricoAgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoDetalheResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.MudancaStatusRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.ReagendamentoItemRequest;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import br.edu.imepac.clinicalapi.agendamento.services.AgendamentoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// rotas de agendamento. a lógica fica toda no AgendamentoService
@RestController
@RequestMapping("/api/agendamentos")
public class AgendamentoController {

    private final AgendamentoService service;

    public AgendamentoController(AgendamentoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AgendamentoResponse criar(@Valid @RequestBody AgendamentoRequest request) {
        return service.criar(request);
    }

    @GetMapping
    public List<AgendamentoResponse> listar(
            @RequestParam(name = "pacienteId", required = false) Long pacienteId,
            @RequestParam(name = "medicoId", required = false) Long medicoId,
            @RequestParam(name = "status", required = false) StatusAgendamento status) {
        return service.listar(pacienteId, medicoId, status);
    }

    @GetMapping("/itens/{itemId}")
    public ItemAgendamentoDetalheResponse buscarItemPorId(@PathVariable("itemId") Long itemId) {
        return service.buscarItemPorId(itemId);
    }

    @GetMapping("/{id}")
    public AgendamentoResponse buscarPorId(@PathVariable("id") Long id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/{id}/historico")
    public List<HistoricoAgendamentoResponse> historico(@PathVariable("id") Long id) {
        return service.historico(id);
    }

    @PutMapping("/{id}")
    public AgendamentoResponse atualizar(@PathVariable("id") Long id,
                                         @Valid @RequestBody AgendamentoAtualizacaoRequest request) {
        return service.atualizar(id, request);
    }

    @PatchMapping("/{id}/status")
    public AgendamentoResponse alterarStatus(@PathVariable("id") Long id,
                                             @Valid @RequestBody MudancaStatusRequest request) {
        return service.alterarStatus(id, request);
    }

    @PatchMapping("/{id}/itens/{itemId}/cancelamento")
    public AgendamentoResponse cancelarItem(@PathVariable("id") Long id,
                                            @PathVariable("itemId") Long itemId,
                                            @Valid @RequestBody CancelamentoItemRequest request) {
        return service.cancelarItem(id, itemId, request);
    }

    @PatchMapping("/{id}/itens/{itemId}/horario")
    public AgendamentoResponse reagendarItem(@PathVariable("id") Long id,
                                             @PathVariable("itemId") Long itemId,
                                             @Valid @RequestBody ReagendamentoItemRequest request) {
        return service.reagendarItem(id, itemId, request);
    }
}

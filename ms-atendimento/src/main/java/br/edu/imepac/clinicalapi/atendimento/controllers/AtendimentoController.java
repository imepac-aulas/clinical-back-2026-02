package br.edu.imepac.clinicalapi.atendimento.controllers;

import br.edu.imepac.clinicalapi.atendimento.dto.AtendimentoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.AtendimentoResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.AtendimentoUpdateRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.EncerrarAtendimentoRequest;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusAtendimento;
import br.edu.imepac.clinicalapi.atendimento.services.AtendimentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/atendimentos")
@RequiredArgsConstructor
@Tag(name = "Atendimentos")
public class AtendimentoController {

    private final AtendimentoService service;

    @PostMapping
    @Operation(summary = "Inicia um atendimento (status EM_ANDAMENTO)")
    public ResponseEntity<AtendimentoResponse> iniciar(@RequestBody @Valid AtendimentoRequest req) {
        AtendimentoResponse criado = service.iniciar(req);
        return ResponseEntity.created(URI.create("/atendimentos/" + criado.id())).body(criado);
    }

    @GetMapping
    @Operation(summary = "Lista atendimentos com filtros opcionais (paginado)")
    public Page<AtendimentoResponse> listar(
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) Long medicoId,
            @RequestParam(required = false) UUID prontuarioId,
            @RequestParam(required = false) StatusAtendimento status,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(size = 20, sort = "inicio", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.listar(pacienteId, medicoId, prontuarioId, status, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca atendimento por id")
    public AtendimentoResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza dados do atendimento em andamento (campos nulos não são alterados)")
    public AtendimentoResponse atualizar(@PathVariable UUID id, @RequestBody @Valid AtendimentoUpdateRequest req) {
        return service.atualizar(id, req);
    }

    @PatchMapping("/{id}/finalizar")
    @Operation(summary = "Finaliza o atendimento (fim padrão = agora)")
    public AtendimentoResponse finalizar(@PathVariable UUID id,
                                         @RequestBody(required = false) EncerrarAtendimentoRequest req) {
        return service.finalizar(id, req);
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancela o atendimento")
    public AtendimentoResponse cancelar(@PathVariable UUID id,
                                        @RequestBody(required = false) EncerrarAtendimentoRequest req) {
        return service.cancelar(id, req);
    }
}

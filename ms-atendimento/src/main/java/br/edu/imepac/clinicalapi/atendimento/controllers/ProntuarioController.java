package br.edu.imepac.clinicalapi.atendimento.controllers;

import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioUpdateRequest;
import br.edu.imepac.clinicalapi.atendimento.services.ProntuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/prontuarios")
@RequiredArgsConstructor
@Tag(name = "Prontuários")
public class ProntuarioController {

    private final ProntuarioService service;

    @PostMapping
    @Operation(summary = "Cria o prontuário de um paciente (um por paciente)")
    public ResponseEntity<ProntuarioResponse> criar(@RequestBody @Valid ProntuarioRequest req) {
        ProntuarioResponse criado = service.criar(req);
        return ResponseEntity.created(URI.create("/prontuarios/" + criado.id())).body(criado);
    }

    @GetMapping
    @Operation(summary = "Lista prontuários (paginado)")
    public Page<ProntuarioResponse> listar(@org.springdoc.core.annotations.ParameterObject @PageableDefault(size = 20, sort = "criadoEm") Pageable pageable) {
        return service.listar(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca prontuário por id")
    public ProntuarioResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @GetMapping("/paciente/{pacienteId}")
    @Operation(summary = "Busca o prontuário de um paciente")
    public ProntuarioResponse buscarPorPaciente(@PathVariable Long pacienteId) {
        return service.buscarPorPaciente(pacienteId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza dados clínicos do prontuário")
    public ProntuarioResponse atualizar(@PathVariable UUID id, @RequestBody @Valid ProntuarioUpdateRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui prontuário sem atendimentos")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

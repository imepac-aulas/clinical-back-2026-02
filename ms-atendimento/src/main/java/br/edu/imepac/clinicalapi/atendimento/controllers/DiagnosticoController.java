package br.edu.imepac.clinicalapi.atendimento.controllers;

import br.edu.imepac.clinicalapi.atendimento.dto.DiagnosticoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.DiagnosticoResponse;
import br.edu.imepac.clinicalapi.atendimento.services.DiagnosticoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Diagnósticos")
public class DiagnosticoController {

    private final DiagnosticoService service;

    @PostMapping("/atendimentos/{atendimentoId}/diagnosticos")
    @Operation(summary = "Registra diagnóstico no atendimento")
    public ResponseEntity<DiagnosticoResponse> criar(@PathVariable UUID atendimentoId, @RequestBody @Valid DiagnosticoRequest req) {
        DiagnosticoResponse criado = service.criar(atendimentoId, req);
        return ResponseEntity.created(URI.create("/diagnosticos/" + criado.id())).body(criado);
    }

    @GetMapping("/atendimentos/{atendimentoId}/diagnosticos")
    @Operation(summary = "Lista diagnóstico do atendimento")
    public List<DiagnosticoResponse> listarPorAtendimento(@PathVariable UUID atendimentoId) {
        return service.listarPorAtendimento(atendimentoId);
    }

    @GetMapping("/diagnosticos/{id}")
    @Operation(summary = "Busca diagnóstico por id")
    public DiagnosticoResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PutMapping("/diagnosticos/{id}")
    @Operation(summary = "Atualiza diagnóstico")
    public DiagnosticoResponse atualizar(@PathVariable UUID id, @RequestBody @Valid DiagnosticoRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/diagnosticos/{id}")
    @Operation(summary = "Exclui diagnóstico")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/pacientes/{pacienteId}/diagnosticos")
    @Operation(summary = "Histórico de diagnósticos do paciente (mais recentes primeiro)")
    public List<DiagnosticoResponse> listarPorPaciente(@PathVariable Long pacienteId) {
        return service.listarPorPaciente(pacienteId);
    }
}

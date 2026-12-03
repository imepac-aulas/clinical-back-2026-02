package br.edu.imepac.clinicalapi.atendimento.controllers;

import br.edu.imepac.clinicalapi.atendimento.dto.RegistroClinicoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.RegistroClinicoResponse;
import br.edu.imepac.clinicalapi.atendimento.services.RegistroClinicoService;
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
@Tag(name = "Registros clínicos")
public class RegistroClinicoController {

    private final RegistroClinicoService service;

    @PostMapping("/atendimentos/{atendimentoId}/registros-clinicos")
    @Operation(summary = "Registra registro clínico no atendimento")
    public ResponseEntity<RegistroClinicoResponse> criar(@PathVariable UUID atendimentoId, @RequestBody @Valid RegistroClinicoRequest req) {
        RegistroClinicoResponse criado = service.criar(atendimentoId, req);
        return ResponseEntity.created(URI.create("/registros-clinicos/" + criado.id())).body(criado);
    }

    @GetMapping("/atendimentos/{atendimentoId}/registros-clinicos")
    @Operation(summary = "Lista registro clínico do atendimento")
    public List<RegistroClinicoResponse> listarPorAtendimento(@PathVariable UUID atendimentoId) {
        return service.listarPorAtendimento(atendimentoId);
    }

    @GetMapping("/registros-clinicos/{id}")
    @Operation(summary = "Busca registro clínico por id")
    public RegistroClinicoResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PutMapping("/registros-clinicos/{id}")
    @Operation(summary = "Atualiza registro clínico")
    public RegistroClinicoResponse atualizar(@PathVariable UUID id, @RequestBody @Valid RegistroClinicoRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/registros-clinicos/{id}")
    @Operation(summary = "Exclui registro clínico")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

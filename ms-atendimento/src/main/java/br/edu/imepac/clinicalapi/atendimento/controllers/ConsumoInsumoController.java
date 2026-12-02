package br.edu.imepac.clinicalapi.atendimento.controllers;

import br.edu.imepac.clinicalapi.atendimento.dto.ConsumoInsumoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ConsumoInsumoResponse;
import br.edu.imepac.clinicalapi.atendimento.services.ConsumoInsumoService;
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
@Tag(name = "Consumo de insumos")
public class ConsumoInsumoController {

    private final ConsumoInsumoService service;

    @PostMapping("/atendimentos/{atendimentoId}/consumos-insumo")
    @Operation(summary = "Registra consumo de insumo no atendimento")
    public ResponseEntity<ConsumoInsumoResponse> criar(@PathVariable UUID atendimentoId, @RequestBody @Valid ConsumoInsumoRequest req) {
        ConsumoInsumoResponse criado = service.criar(atendimentoId, req);
        return ResponseEntity.created(URI.create("/consumos-insumo/" + criado.id())).body(criado);
    }

    @GetMapping("/atendimentos/{atendimentoId}/consumos-insumo")
    @Operation(summary = "Lista consumo de insumo do atendimento")
    public List<ConsumoInsumoResponse> listarPorAtendimento(@PathVariable UUID atendimentoId) {
        return service.listarPorAtendimento(atendimentoId);
    }

    @GetMapping("/consumos-insumo/{id}")
    @Operation(summary = "Busca consumo de insumo por id")
    public ConsumoInsumoResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PutMapping("/consumos-insumo/{id}")
    @Operation(summary = "Atualiza consumo de insumo")
    public ConsumoInsumoResponse atualizar(@PathVariable UUID id, @RequestBody @Valid ConsumoInsumoRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/consumos-insumo/{id}")
    @Operation(summary = "Exclui consumo de insumo")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

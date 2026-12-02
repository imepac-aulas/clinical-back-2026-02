package br.edu.imepac.clinicalapi.atendimento.controllers;

import br.edu.imepac.clinicalapi.atendimento.dto.PrescricaoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.PrescricaoResponse;
import br.edu.imepac.clinicalapi.atendimento.services.PrescricaoService;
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
@Tag(name = "Prescrições")
public class PrescricaoController {

    private final PrescricaoService service;

    @PostMapping("/atendimentos/{atendimentoId}/prescricoes")
    @Operation(summary = "Registra prescrição no atendimento")
    public ResponseEntity<PrescricaoResponse> criar(@PathVariable UUID atendimentoId, @RequestBody @Valid PrescricaoRequest req) {
        PrescricaoResponse criado = service.criar(atendimentoId, req);
        return ResponseEntity.created(URI.create("/prescricoes/" + criado.id())).body(criado);
    }

    @GetMapping("/atendimentos/{atendimentoId}/prescricoes")
    @Operation(summary = "Lista prescrição do atendimento")
    public List<PrescricaoResponse> listarPorAtendimento(@PathVariable UUID atendimentoId) {
        return service.listarPorAtendimento(atendimentoId);
    }

    @GetMapping("/prescricoes/{id}")
    @Operation(summary = "Busca prescrição por id")
    public PrescricaoResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PutMapping("/prescricoes/{id}")
    @Operation(summary = "Atualiza prescrição")
    public PrescricaoResponse atualizar(@PathVariable UUID id, @RequestBody @Valid PrescricaoRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/prescricoes/{id}")
    @Operation(summary = "Exclui prescrição")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

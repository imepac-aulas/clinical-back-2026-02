package br.edu.imepac.clinicalapi.atendimento.controllers;

import br.edu.imepac.clinicalapi.atendimento.dto.SolicitacaoExameRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.SolicitacaoExameResponse;
import br.edu.imepac.clinicalapi.atendimento.services.SolicitacaoExameService;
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
@Tag(name = "Solicitações de exame")
public class SolicitacaoExameController {

    private final SolicitacaoExameService service;

    @PostMapping("/atendimentos/{atendimentoId}/solicitacoes-exame")
    @Operation(summary = "Registra solicitação de exame no atendimento")
    public ResponseEntity<SolicitacaoExameResponse> criar(@PathVariable UUID atendimentoId, @RequestBody @Valid SolicitacaoExameRequest req) {
        SolicitacaoExameResponse criado = service.criar(atendimentoId, req);
        return ResponseEntity.created(URI.create("/solicitacoes-exame/" + criado.id())).body(criado);
    }

    @GetMapping("/atendimentos/{atendimentoId}/solicitacoes-exame")
    @Operation(summary = "Lista solicitação de exame do atendimento")
    public List<SolicitacaoExameResponse> listarPorAtendimento(@PathVariable UUID atendimentoId) {
        return service.listarPorAtendimento(atendimentoId);
    }

    @GetMapping("/solicitacoes-exame/{id}")
    @Operation(summary = "Busca solicitação de exame por id")
    public SolicitacaoExameResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PutMapping("/solicitacoes-exame/{id}")
    @Operation(summary = "Atualiza solicitação de exame")
    public SolicitacaoExameResponse atualizar(@PathVariable UUID id, @RequestBody @Valid SolicitacaoExameRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/solicitacoes-exame/{id}")
    @Operation(summary = "Exclui solicitação de exame")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

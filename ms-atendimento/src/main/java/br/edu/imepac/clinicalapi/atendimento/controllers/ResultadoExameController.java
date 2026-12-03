package br.edu.imepac.clinicalapi.atendimento.controllers;

import br.edu.imepac.clinicalapi.atendimento.dto.ResultadoExameRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ResultadoExameResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.ResultadoExameUpdateRequest;
import br.edu.imepac.clinicalapi.atendimento.services.ResultadoExameService;
import br.edu.imepac.clinicalapi.atendimento.dto.AnexoClinicoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.AnexoClinicoResponse;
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
@Tag(name = "Resultados de exame")
public class ResultadoExameController {

    private final ResultadoExameService service;

    @PostMapping("/atendimentos/{atendimentoId}/resultados-exame")
    @Operation(summary = "Registra resultado de exame no atendimento")
    public ResponseEntity<ResultadoExameResponse> criar(@PathVariable UUID atendimentoId, @RequestBody @Valid ResultadoExameRequest req) {
        ResultadoExameResponse criado = service.criar(atendimentoId, req);
        return ResponseEntity.created(URI.create("/resultados-exame/" + criado.id())).body(criado);
    }

    @GetMapping("/atendimentos/{atendimentoId}/resultados-exame")
    @Operation(summary = "Lista resultado de exame do atendimento")
    public List<ResultadoExameResponse> listarPorAtendimento(@PathVariable UUID atendimentoId) {
        return service.listarPorAtendimento(atendimentoId);
    }

    @GetMapping("/resultados-exame/{id}")
    @Operation(summary = "Busca resultado de exame por id")
    public ResultadoExameResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PutMapping("/resultados-exame/{id}")
    @Operation(summary = "Atualiza resultado de exame")
    public ResultadoExameResponse atualizar(@PathVariable UUID id, @RequestBody @Valid ResultadoExameUpdateRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/resultados-exame/{id}")
    @Operation(summary = "Exclui resultado de exame")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/resultados-exame/{id}/publicar")
    @Operation(summary = "Publica o resultado (exige laudo ou anexo; depois de publicado não pode ser alterado)")
    public ResultadoExameResponse publicar(@PathVariable UUID id) {
        return service.publicar(id);
    }

    @PostMapping("/resultados-exame/{id}/anexos")
    @Operation(summary = "Adiciona um anexo ao resultado")
    public ResponseEntity<AnexoClinicoResponse> adicionarAnexo(@PathVariable UUID id,
                                                               @RequestBody @Valid AnexoClinicoRequest req) {
        AnexoClinicoResponse criado = service.adicionarAnexo(id, req);
        return ResponseEntity.created(URI.create("/anexos/" + criado.id())).body(criado);
    }

    @DeleteMapping("/anexos/{anexoId}")
    @Operation(summary = "Remove um anexo de resultado ainda não publicado")
    public ResponseEntity<Void> removerAnexo(@PathVariable UUID anexoId) {
        service.removerAnexo(anexoId);
        return ResponseEntity.noContent().build();
    }
}

package br.edu.imepac.clinicalapi.estoque.estoque.reservas.controller;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemKitQuantidadeRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemKitRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemKitResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.KitRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.KitResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.service.KitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/kits")
@RequiredArgsConstructor
@Tag(name = "Kits de procedimento", description = "Conjuntos de materiais por procedimento")
public class KitController {

    private final KitService kitService;

    @PostMapping
    @Operation(summary = "Criar kit (inicialmente vazio)")
    public ResponseEntity<KitResponse> criar(@Valid @RequestBody KitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kitService.criar(request));
    }

    @GetMapping
    @Operation(summary = "Listar kits", description = "Use ?ativo=true ou ?ativo=false para filtrar")
    public List<KitResponse> listar(@RequestParam(required = false) Boolean ativo) {
        return kitService.listar(ativo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar kit por ID")
    public KitResponse buscar(@PathVariable UUID id) {
        return kitService.buscar(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar kit")
    public KitResponse atualizar(@PathVariable UUID id, @Valid @RequestBody KitRequest request) {
        return kitService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Desativar kit (exclusão lógica)")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        kitService.desativar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/itens")
    @Operation(summary = "Adicionar item ao kit")
    public ResponseEntity<ItemKitResponse> adicionarItem(@PathVariable UUID id,
                                                         @Valid @RequestBody ItemKitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kitService.adicionarItem(id, request));
    }

    @GetMapping("/{id}/itens")
    @Operation(summary = "Listar itens do kit")
    public List<ItemKitResponse> listarItens(@PathVariable UUID id) {
        return kitService.listarItens(id);
    }

    @PutMapping("/{id}/itens/{itemId}")
    @Operation(summary = "Atualizar a quantidade de um item do kit")
    public ItemKitResponse atualizarItem(@PathVariable UUID id, @PathVariable UUID itemId,
                                         @Valid @RequestBody ItemKitQuantidadeRequest request) {
        return kitService.atualizarItem(id, itemId, request);
    }

    @DeleteMapping("/{id}/itens/{itemId}")
    @Operation(summary = "Remover item do kit")
    public ResponseEntity<Void> removerItem(@PathVariable UUID id, @PathVariable UUID itemId) {
        kitService.removerItem(id, itemId);
        return ResponseEntity.noContent().build();
    }
}

package br.edu.imepac.clinicalapi.estoque.estoque.reservas.controller;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.DisponibilidadeResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.service.DisponibilidadeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/estoque/disponibilidade")
@RequiredArgsConstructor
@Tag(name = "Disponibilidade", description = "Saldo disponível = saldo físico menos reservas ativas")
public class DisponibilidadeController {

    private final DisponibilidadeService disponibilidadeService;

    @GetMapping
    @Operation(summary = "Consultar disponibilidade de um produto ou de um kit",
            description = "Informe exatamente um entre produtoId e kitProcedimentoId. "
                    + "A quantidade (padrão 1) multiplica o kit.")
    public DisponibilidadeResponse consultar(@RequestParam(required = false) UUID produtoId,
                                             @RequestParam(required = false) UUID kitProcedimentoId,
                                             @RequestParam(required = false) Integer quantidade) {
        return disponibilidadeService.consultar(produtoId, kitProcedimentoId, quantidade);
    }
}

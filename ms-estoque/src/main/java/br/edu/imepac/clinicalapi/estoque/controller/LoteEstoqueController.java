package br.edu.imepac.clinicalapi.estoque.controller;

import br.edu.imepac.clinicalapi.estoque.estoque.LoteEstoque;
import br.edu.imepac.clinicalapi.estoque.estoque.MovimentacaoEstoque;
import br.edu.imepac.clinicalapi.estoque.estoque.PerdaDescarte;
import br.edu.imepac.clinicalapi.estoque.service.LoteEstoqueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/estoque")
public class LoteEstoqueController {

    @Autowired
    private LoteEstoqueService loteEstoqueService;

    // Rota 1: Listar todos os lotes de materiais ativos por validade
    @GetMapping("/lotes")
    public ResponseEntity<List<LoteEstoque>> listarLotes() {
        return ResponseEntity.ok(loteEstoqueService.listarLotesDisponiveis());
    }

    // Rota 2: Registrar uma entrada ou saída de materiais (seringas, luvas, etc.)
    @PostMapping("/movimentar")
    public ResponseEntity<MovimentacaoEstoque> movimentar(
            @RequestParam UUID loteId,
            @RequestParam Integer quantidade,
            @RequestParam String tipo,
            @RequestParam String origem,
            @RequestParam String justificativa) {
        return ResponseEntity.ok(loteEstoqueService.movimentarEstoque(loteId, quantidade, tipo, origem, justificativa));
    }

    // Rota 3: Registrar perdas ou descartes de materiais vencidos ou danificados
    @PostMapping("/perda")
    public ResponseEntity<PerdaDescarte> registrarPerda(
            @RequestParam UUID loteId,
            @RequestParam Integer quantidade,
            @RequestParam String tipoPerda,
            @RequestParam String justificativa) {
        return ResponseEntity.ok(loteEstoqueService.registrarPerda(loteId, quantidade, tipoPerda, justificativa));
    }
}

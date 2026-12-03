package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.service.ControleEstoqueService;
import br.edu.imepac.clinicalapi.estoque.estoque.LoteEstoque;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/estoque")
public class ControleEstoqueController {
    private final ControleEstoqueService service;
    public record Transferencia(@jakarta.validation.constraints.NotNull UUID loteId, @jakarta.validation.constraints.NotNull UUID localDestinoId, @jakarta.validation.constraints.Positive int quantidade) {}
    @PostMapping("/transferencias") public LoteEstoque transferir(@jakarta.validation.Valid @RequestBody Transferencia r) { return service.transferir(r.loteId(),r.localDestinoId(),r.quantidade()); }
    @GetMapping("/alertas/estoque-minimo") public List<ControleEstoqueService.AlertaSaldo> saldo() { return service.alertasSaldo(); }
    @GetMapping("/alertas/validade") public List<LoteEstoque> validade(@RequestParam(defaultValue="30") int dias) { return service.alertasValidade(dias); }
}

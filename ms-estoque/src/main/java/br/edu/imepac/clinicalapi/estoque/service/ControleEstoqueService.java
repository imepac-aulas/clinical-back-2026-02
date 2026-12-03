package br.edu.imepac.clinicalapi.estoque.service;

import br.edu.imepac.clinicalapi.estoque.estoque.*;
import br.edu.imepac.clinicalapi.estoque.repository.*;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service @RequiredArgsConstructor
public class ControleEstoqueService {
    private final LoteEstoqueRepository lotes;
    private final LocalEstoqueRepository locais;
    private final ProdutoRepository produtos;
    private final LoteEstoqueService estoque;
    public record AlertaSaldo(UUID produtoId, String nome, long disponivel, int minimo) {}
    @Transactional
    public LoteEstoque transferir(UUID origemId, UUID destinoId, int quantidade) {
        var origem = lotes.lockId(origemId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Lote inexistente"));
        var destino = locais.findById(destinoId).filter(l -> Boolean.TRUE.equals(l.getAtivo())).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"Destino inválido"));
        if (origem.getLocalEstoque().getId().equals(destinoId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Locais iguais");
        estoque.movimentarEstoque(origemId, quantidade, "SAIDA", "TRANSFERENCIA", "Destino: "+destinoId);
        var novo = new LoteEstoque();
        novo.setProdutoId(origem.getProdutoId()); novo.setCodigoLote(origem.getCodigoLote()); novo.setDataValidade(origem.getDataValidade()); novo.setLocalEstoque(destino); novo.setSaldo(0);
        novo = lotes.save(novo);
        estoque.movimentarEstoque(novo.getId(), quantidade, "ENTRADA", "TRANSFERENCIA", "Origem: "+origemId);
        return novo;
    }
    @Transactional(readOnly=true)
    public List<AlertaSaldo> alertasSaldo() {
        return produtos.findAll().stream().filter(p -> Boolean.TRUE.equals(p.getAtivo())).map(p -> new AlertaSaldo(p.getId(),p.getNome(),lotes.findByProdutoIdAndDataValidadeAfterOrderByDataValidadeAsc(p.getId(),LocalDate.now()).stream().filter(l -> Boolean.TRUE.equals(l.getLocalEstoque().getAtivo())).mapToLong(l -> l.getSaldo()-l.getQuantidadeReservada()).sum(),p.getEstoqueMinimo())).filter(a -> a.disponivel() <= a.minimo()).toList();
    }
    @Transactional(readOnly=true)
    public List<LoteEstoque> alertasValidade(int dias) {
        if(dias<0 || dias>365) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Dias deve estar entre 0 e 365");
        return lotes.findAll().stream().filter(l -> l.getSaldo()>0 && !l.getDataValidade().isAfter(LocalDate.now().plusDays(dias))).sorted(Comparator.comparing(LoteEstoque::getDataValidade)).toList();
    }
}

package br.edu.imepac.clinicalapi.estoque.service;

import br.edu.imepac.clinicalapi.estoque.estoque.LoteEstoque;
import br.edu.imepac.clinicalapi.estoque.estoque.MovimentacaoEstoque;
import br.edu.imepac.clinicalapi.estoque.estoque.PerdaDescarte;
import br.edu.imepac.clinicalapi.estoque.repository.LoteEstoqueRepository;
import br.edu.imepac.clinicalapi.estoque.repository.MovimentacaoEstoqueRepository;
import br.edu.imepac.clinicalapi.estoque.repository.PerdaDescarteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class LoteEstoqueService {

    @Autowired
    private LoteEstoqueRepository loteEstoqueRepository;

    @Autowired
    private MovimentacaoEstoqueRepository movimentacaoEstoqueRepository;

    @Autowired
    private PerdaDescarteRepository perdaDescarteRepository;

    // 1. Busca os lotes ativos ordenados por validade (Regra FEFO exigida pelo professor)
    public List<LoteEstoque> listarLotesDisponiveis() {
        return loteEstoqueRepository.findByDataValidadeAfterOrderByDataValidadeAsc(LocalDate.now());
    }

    // 2. Realiza a movimentação de estoque (+ Entrada ou - Saída) com trava de saldo
    @Transactional
    public MovimentacaoEstoque movimentarEstoque(UUID loteId, Integer quantidade, String tipo, String origem, String justificativa) {
        if (quantidade == null || quantidade <= 0) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Quantidade inválida");
        LoteEstoque lote = loteEstoqueRepository.lockId(loteId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Lote não encontrado"));

        if (!"SAIDA".equalsIgnoreCase(tipo) && !"ENTRADA".equalsIgnoreCase(tipo)) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Tipo inválido");
        if (origem == null || origem.isBlank()) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Origem obrigatória");
        if (tipo.equalsIgnoreCase("SAIDA")) {
            if (!lote.getDataValidade().isAfter(LocalDate.now())) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Lote vencido");
            if (lote.getSaldo() - lote.getQuantidadeReservada() < quantidade) {
                throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Saldo insuficiente");
            }
            lote.setSaldo(lote.getSaldo() - quantidade);
        } else if (tipo.equalsIgnoreCase("ENTRADA")) {
            if (!lote.getDataValidade().isAfter(LocalDate.now())) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Lote vencido");
            try { lote.setSaldo(Math.addExact(lote.getSaldo(), quantidade)); } catch (ArithmeticException ex) { throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Saldo excede limite"); }
        }

        loteEstoqueRepository.save(lote);

        MovimentacaoEstoque movimentacao = new MovimentacaoEstoque();
        movimentacao.setLoteEstoque(lote);
        movimentacao.setTipoMovimentacao(tipo.toUpperCase());
        movimentacao.setOrigemMovimentacao(origem.toUpperCase());
        movimentacao.setQuantidade(quantidade);
        movimentacao.setDataHoraMovimentacao(LocalDateTime.now());
        movimentacao.setJustificativa(justificativa);

        return movimentacaoEstoqueRepository.save(movimentacao);
    }

    // 3. Registra perdas e descartes (vencimento, avaria, etc.) diminuindo o saldo
    @Transactional
    public PerdaDescarte registrarPerda(UUID loteId, Integer quantidade, String tipoPerda, String justificativa) {
        if (quantidade == null || quantidade <= 0) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Quantidade inválida");
        LoteEstoque lote = loteEstoqueRepository.lockId(loteId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Lote não encontrado"));

        if (lote.getSaldo() - lote.getQuantidadeReservada() < quantidade) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Saldo insuficiente");
        }

        lote.setSaldo(lote.getSaldo() - quantidade);
        loteEstoqueRepository.save(lote);

        PerdaDescarte perda = new PerdaDescarte();
        perda.setLoteEstoque(lote);
        if(tipoPerda==null || tipoPerda.isBlank()) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Tipo de perda obrigatório");
        perda.setTipoPerdaDescarte(tipoPerda.toUpperCase());
        perda.setQuantidade(quantidade);
        perda.setDataHoraRegistro(LocalDateTime.now());
        perda.setJustificativa(justificativa);

        MovimentacaoEstoque movimento = new MovimentacaoEstoque();
        movimento.setLoteEstoque(lote); movimento.setQuantidade(quantidade); movimento.setTipoMovimentacao("SAIDA"); movimento.setOrigemMovimentacao("DESCARTE"); movimento.setJustificativa(justificativa);
        movimentacaoEstoqueRepository.save(movimento);
        return perdaDescarteRepository.save(perda);
    }
}

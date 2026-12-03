package br.edu.imepac.clinicalapi.estoque.repository;

import br.edu.imepac.clinicalapi.estoque.estoque.LoteEstoque;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface LoteEstoqueRepository extends JpaRepository<LoteEstoque, UUID> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select l from LoteEstoque l where l.id = :id")
    java.util.Optional<LoteEstoque> lockId(@org.springframework.data.repository.query.Param("id") UUID id);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select l from LoteEstoque l where l.produtoId = :produto and l.dataValidade > :hoje order by l.dataValidade, l.id")
    List<LoteEstoque> lockProduto(@org.springframework.data.repository.query.Param("produto") UUID produto,@org.springframework.data.repository.query.Param("hoje") LocalDate hoje);
    List<LoteEstoque> findByProdutoIdAndDataValidadeAfterOrderByDataValidadeAsc(UUID produtoId, LocalDate dataAtual);
    // Regra FEFO: Busca lotes ordenados por vencimento, escondendo os vencidos
    List<LoteEstoque> findByDataValidadeAfterOrderByDataValidadeAsc(LocalDate dataAtual);
}

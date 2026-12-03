package br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemKit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemKitRepository extends JpaRepository<ItemKit, UUID> {

    List<ItemKit> findByKitProcedimentoId(UUID kitProcedimentoId);

    Optional<ItemKit> findByIdAndKitProcedimentoId(UUID id, UUID kitProcedimentoId);

    boolean existsByKitProcedimentoIdAndProdutoId(UUID kitProcedimentoId, UUID produtoId);
}

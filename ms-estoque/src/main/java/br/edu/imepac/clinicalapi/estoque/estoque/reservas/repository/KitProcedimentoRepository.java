package br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.KitProcedimento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface KitProcedimentoRepository extends JpaRepository<KitProcedimento, UUID> {

    List<KitProcedimento> findByAtivoOrderByNomeAsc(Boolean ativo);

    List<KitProcedimento> findAllByOrderByNomeAsc();
}

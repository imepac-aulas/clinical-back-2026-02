package br.edu.imepac.clinicalapi.estoque.repository;

import br.edu.imepac.clinicalapi.estoque.estoque.RecebimentoCompra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface RecebimentoCompraRepository extends JpaRepository<RecebimentoCompra, UUID> {
}

package br.edu.imepac.clinicalapi.estoque.repository;

import br.edu.imepac.clinicalapi.estoque.estoque.PerdaDescarte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface PerdaDescarteRepository extends JpaRepository<PerdaDescarte, UUID> {
}

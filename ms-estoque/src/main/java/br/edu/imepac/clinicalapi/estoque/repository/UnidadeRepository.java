package br.edu.imepac.clinicalapi.estoque.repository;
import br.edu.imepac.clinicalapi.estoque.estoque.Unidade;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface UnidadeRepository extends JpaRepository<Unidade,UUID> {}

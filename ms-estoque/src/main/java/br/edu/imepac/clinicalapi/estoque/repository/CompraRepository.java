package br.edu.imepac.clinicalapi.estoque.repository;
import br.edu.imepac.clinicalapi.estoque.estoque.Compra;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
public interface CompraRepository extends JpaRepository<Compra,UUID> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from Compra c where c.id = :id") Optional<Compra> lockId(@Param("id") UUID id);
}

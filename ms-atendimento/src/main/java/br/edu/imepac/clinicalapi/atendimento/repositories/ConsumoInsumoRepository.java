package br.edu.imepac.clinicalapi.atendimento.repositories;

import br.edu.imepac.clinicalapi.atendimento.entities.ConsumoInsumo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConsumoInsumoRepository extends JpaRepository<ConsumoInsumo, UUID> {

    List<ConsumoInsumo> findByAtendimentoIdOrderByRegistradoEmAsc(UUID atendimentoId);
}

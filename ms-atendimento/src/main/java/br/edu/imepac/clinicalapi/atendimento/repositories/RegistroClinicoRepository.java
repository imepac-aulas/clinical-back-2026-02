package br.edu.imepac.clinicalapi.atendimento.repositories;

import br.edu.imepac.clinicalapi.atendimento.entities.RegistroClinico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RegistroClinicoRepository extends JpaRepository<RegistroClinico, UUID> {

    List<RegistroClinico> findByAtendimentoIdOrderByRegistradoEmAsc(UUID atendimentoId);
}

package br.edu.imepac.clinicalapi.atendimento.repositories;

import br.edu.imepac.clinicalapi.atendimento.entities.Prescricao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PrescricaoRepository extends JpaRepository<Prescricao, UUID> {

    List<Prescricao> findByAtendimentoIdOrderByEmitidaEmAsc(UUID atendimentoId);
}

package br.edu.imepac.clinicalapi.atendimento.repositories;

import br.edu.imepac.clinicalapi.atendimento.entities.SolicitacaoExame;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SolicitacaoExameRepository extends JpaRepository<SolicitacaoExame, UUID> {

    List<SolicitacaoExame> findByAtendimentoIdOrderBySolicitadaEmAsc(UUID atendimentoId);
}

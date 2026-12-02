package br.edu.imepac.clinicalapi.atendimento.repositories;

import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface AtendimentoRepository extends JpaRepository<Atendimento, UUID>,
        JpaSpecificationExecutor<Atendimento> {

    boolean existsByProntuarioId(UUID prontuarioId);

    boolean existsByItemAgendamentoId(Long itemAgendamentoId);
}

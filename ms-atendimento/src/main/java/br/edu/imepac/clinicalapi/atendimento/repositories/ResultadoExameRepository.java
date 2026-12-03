package br.edu.imepac.clinicalapi.atendimento.repositories;

import br.edu.imepac.clinicalapi.atendimento.entities.ResultadoExame;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ResultadoExameRepository extends JpaRepository<ResultadoExame, UUID> {

    List<ResultadoExame> findByAtendimentoId(UUID atendimentoId);
}

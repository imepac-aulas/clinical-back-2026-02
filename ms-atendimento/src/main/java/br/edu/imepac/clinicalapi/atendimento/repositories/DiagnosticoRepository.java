package br.edu.imepac.clinicalapi.atendimento.repositories;

import br.edu.imepac.clinicalapi.atendimento.entities.Diagnostico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DiagnosticoRepository extends JpaRepository<Diagnostico, UUID> {

    List<Diagnostico> findByAtendimentoIdOrderByDataDiagnosticoAsc(UUID atendimentoId);

    List<Diagnostico> findByPacienteIdOrderByDataDiagnosticoDesc(Long pacienteId);
}

package br.edu.imepac.clinicalapi.atendimento.repositories;

import br.edu.imepac.clinicalapi.atendimento.entities.Prontuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface ProntuarioRepository extends JpaRepository<Prontuario, UUID> {

    Optional<Prontuario> findByPacienteId(Long pacienteId);

    boolean existsByPacienteId(Long pacienteId);
}

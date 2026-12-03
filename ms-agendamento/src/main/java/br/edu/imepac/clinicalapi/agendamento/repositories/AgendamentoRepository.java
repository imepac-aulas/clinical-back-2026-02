package br.edu.imepac.clinicalapi.agendamento.repositories;

import br.edu.imepac.clinicalapi.agendamento.entities.Agendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    List<Agendamento> findAllByOrderByCriadoEmDesc();

    List<Agendamento> findByPacienteIdOrderByCriadoEmDesc(Long pacienteId);

    List<Agendamento> findByStatusOrderByCriadoEmDesc(StatusAgendamento status);

    @Query("select distinct a from Agendamento a join a.itens i "
            + "where i.medicoId = :medicoId order by a.criadoEm desc")
    List<Agendamento> buscarPorMedico(@Param("medicoId") Long medicoId);
}

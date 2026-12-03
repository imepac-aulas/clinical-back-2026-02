package br.edu.imepac.clinicalapi.agendamento.repositories;

import br.edu.imepac.clinicalapi.agendamento.entities.BloqueioAgenda;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BloqueioAgendaRepository extends JpaRepository<BloqueioAgenda, Long> {

    // conta os bloqueios que se cruzam com o intervalo
    @Query("select count(b) from BloqueioAgenda b "
            + "where b.agenda.id = :agendaId "
            + "and b.inicio < :fim and b.fim > :inicio")
    long contarSobrepostos(@Param("agendaId") Long agendaId,
                           @Param("inicio") LocalDateTime inicio,
                           @Param("fim") LocalDateTime fim);
}

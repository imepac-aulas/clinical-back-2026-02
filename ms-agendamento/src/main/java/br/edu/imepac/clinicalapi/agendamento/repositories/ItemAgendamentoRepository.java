package br.edu.imepac.clinicalapi.agendamento.repositories;

import br.edu.imepac.clinicalapi.agendamento.entities.ItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemAgendamentoRepository extends JpaRepository<ItemAgendamento, Long> {

    // conta itens do médico que se cruzam com o intervalo.
    // ignora os cancelados e o item que está sendo reagendado
    @Query("select count(i) from ItemAgendamento i "
            + "where i.medicoId = :medicoId "
            + "and i.status <> :cancelado "
            + "and i.id <> :ignorarId "
            + "and i.inicio < :fim and i.fim > :inicio")
    long contarConflitos(@Param("medicoId") Long medicoId,
                         @Param("inicio") LocalDateTime inicio,
                         @Param("fim") LocalDateTime fim,
                         @Param("ignorarId") Long ignorarId,
                         @Param("cancelado") StatusItemAgendamento cancelado);

    // itens não cancelados do médico que se cruzam com o intervalo (usado pra montar os horários livres)
    @Query("select i from ItemAgendamento i "
            + "where i.medicoId = :medicoId "
            + "and i.status <> :cancelado "
            + "and i.inicio < :fim and i.fim > :inicio "
            + "order by i.inicio")
    List<ItemAgendamento> buscarOcupados(@Param("medicoId") Long medicoId,
                                         @Param("inicio") LocalDateTime inicio,
                                         @Param("fim") LocalDateTime fim,
                                         @Param("cancelado") StatusItemAgendamento cancelado);
}

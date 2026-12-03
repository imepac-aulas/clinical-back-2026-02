package br.edu.imepac.clinicalapi.agendamento.repositories;

import br.edu.imepac.clinicalapi.agendamento.entities.AgendaMedico;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AgendaMedicoRepository extends JpaRepository<AgendaMedico, Long> {

    Optional<AgendaMedico> findByMedicoId(Long medicoId);

    boolean existsByMedicoId(Long medicoId);

    // trava a linha da agenda do médico até o fim da transação. quem chega depois fica esperando
    // e só então confere o conflito de horário. sem isso, dois pedidos ao mesmo tempo passavam os dois
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AgendaMedico a where a.medicoId = :medicoId")
    Optional<AgendaMedico> buscarPorMedicoParaAtualizar(@Param("medicoId") Long medicoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AgendaMedico a where a.id = :id")
    Optional<AgendaMedico> buscarParaAtualizar(@Param("id") Long id);
}

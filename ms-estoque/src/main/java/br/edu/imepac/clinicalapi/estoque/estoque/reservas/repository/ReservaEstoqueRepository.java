package br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ReservaEstoque;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservaEstoqueRepository extends JpaRepository<ReservaEstoque, UUID> {

    /**
     * Busca a reserva com bloqueio pessimista de escrita (SELECT ... FOR UPDATE).
     * Garante que confirmar/cancelar/consumir/expirar da MESMA reserva sejam serializados,
     * evitando baixa duplicada quando a mesma requisição chega duas vezes ao mesmo tempo.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReservaEstoque r where r.id = :id")
    Optional<ReservaEstoque> findByIdParaAtualizacao(@Param("id") UUID id);

    List<ReservaEstoque> findAllByOrderByCriadaEmDesc();

    List<ReservaEstoque> findByAgendamentoIdOrderByCriadaEmDesc(UUID agendamentoId);

    List<ReservaEstoque> findByStatusOrderByCriadaEmDesc(StatusReserva status);

    List<ReservaEstoque> findByAgendamentoIdAndStatusOrderByCriadaEmDesc(UUID agendamentoId, StatusReserva status);

    @Query("select r.id from ReservaEstoque r where r.status in :status and r.expiraEm < :agora")
    List<UUID> findIdsVencidos(@Param("status") Collection<StatusReserva> status,
                               @Param("agora") LocalDateTime agora);
}

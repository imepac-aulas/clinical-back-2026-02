package br.edu.imepac.clinicalapi.estoque.estoque.reservas.job;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.ReservaEstoqueRepository;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.service.ReservaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Expiração automática: libera o bloqueio das reservas PENDENTE/CONFIRMADA vencidas. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReservaExpiracaoJob {

    private final ReservaEstoqueRepository reservaRepository;
    private final ReservaService reservaService;

    @Scheduled(fixedDelayString = "${estoque.reserva.expiracao-intervalo-ms:60000}")
    public void expirarVencidas() {
        List<UUID> ids = reservaRepository.findIdsVencidos(
                List.of(StatusReserva.PENDENTE, StatusReserva.CONFIRMADA), LocalDateTime.now());
        for (UUID id : ids) {
            try {
                reservaService.expirar(id);
            } catch (RuntimeException e) {
                log.warn("Não foi possível expirar a reserva {}: {}", id, e.getMessage());
            }
        }
    }
}

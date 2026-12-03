package br.edu.imepac.clinicalapi.estoque.estoque.reservas.controller;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ConsumirReservaRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaDetalheResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.service.ReservaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reservas")
@RequiredArgsConstructor
@Tag(name = "Reservas de estoque", description = "Reserva, confirmação, cancelamento e consumo de materiais")
public class ReservaController {

    private final ReservaService reservaService;

    @PostMapping
    @Operation(summary = "Criar reserva a partir de um kit",
            description = "Bloqueia os materiais por lote sem reduzir o estoque físico. "
                    + "Retorna 409 se algum item estiver indisponível (não existe reserva parcial).")
    public ResponseEntity<ReservaResponse> criar(@Valid @RequestBody ReservaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.criar(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar reserva por ID (com itens e alocações por lote)")
    public ReservaDetalheResponse buscar(@PathVariable UUID id) {
        return reservaService.buscar(id);
    }

    @GetMapping
    @Operation(summary = "Listar reservas", description = "Filtros opcionais: agendamentoId e status")
    public List<ReservaDetalheResponse> listar(@RequestParam(required = false) UUID agendamentoId,
                                               @RequestParam(required = false) StatusReserva status) {
        return reservaService.listar(agendamentoId, status);
    }

    @PostMapping("/{id}/confirmar")
    @Operation(summary = "Confirmar reserva pendente (idempotente)")
    public ReservaResponse confirmar(@PathVariable UUID id) {
        return reservaService.confirmar(id);
    }

    @PostMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar reserva e liberar o bloqueio (idempotente)")
    public ReservaResponse cancelar(@PathVariable UUID id) {
        return reservaService.cancelar(id);
    }

    @PostMapping("/{id}/consumir")
    @Operation(summary = "Consumir reserva confirmada (baixa física uma única vez; idempotente)",
            description = "Corpo opcional: responsavelId. Sem ele, usa o solicitante da reserva.")
    public ReservaResponse consumir(@PathVariable UUID id,
                                    @RequestBody(required = false) ConsumirReservaRequest request) {
        return reservaService.consumir(id, request);
    }
}

package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;

import java.util.UUID;

/** Resposta no formato do contrato: reservaId, status e mensagem. */
public record ReservaResponse(UUID reservaId, StatusReserva status, String mensagem) {
}

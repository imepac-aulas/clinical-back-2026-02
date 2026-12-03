package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import java.util.UUID;

/** Corpo opcional do consumo. Se responsavelId não for informado, usa o solicitante da reserva. */
public record ConsumirReservaRequest(UUID responsavelId) {
}

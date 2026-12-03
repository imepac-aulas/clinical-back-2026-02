package br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ReservaEstoque;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ReservaDetalheResponse(
        UUID id,
        UUID agendamentoId,
        UUID solicitanteId,
        LocalDateTime criadaEm,
        LocalDateTime expiraEm,
        StatusReserva status,
        List<ItemReservaResponse> itens) {

    public static ReservaDetalheResponse from(ReservaEstoque r) {
        return new ReservaDetalheResponse(r.getId(), r.getAgendamentoId(), r.getSolicitanteId(),
                r.getCriadaEm(), r.getExpiraEm(), r.getStatus(),
                r.getItens().stream().map(ItemReservaResponse::from).toList());
    }
}

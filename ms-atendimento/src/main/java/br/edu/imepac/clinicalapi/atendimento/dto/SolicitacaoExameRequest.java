package br.edu.imepac.clinicalapi.atendimento.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record SolicitacaoExameRequest(
        UUID diagnosticoId,
        String indicacaoClinica,
        @NotEmpty(message = "a solicitação precisa ter ao menos um exame") List<@Valid ItemSolicitacaoExameRequest> itens
) {
}

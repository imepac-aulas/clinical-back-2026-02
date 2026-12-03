package br.edu.imepac.clinicalapi.atendimento.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record PrescricaoRequest(
        String orientacoes,
        @NotEmpty(message = "a prescrição precisa ter ao menos um item") List<@Valid ItemPrescricaoRequest> itens
) {
}

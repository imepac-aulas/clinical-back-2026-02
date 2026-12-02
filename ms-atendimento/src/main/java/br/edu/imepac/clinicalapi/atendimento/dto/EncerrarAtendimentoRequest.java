package br.edu.imepac.clinicalapi.atendimento.dto;

import java.time.LocalDateTime;

/** Corpo opcional para finalizar/cancelar um atendimento. */
public record EncerrarAtendimentoRequest(
        LocalDateTime fim,
        String observacoes
) {
}

package br.edu.imepac.clinicalapi.atendimento.dto;

import java.time.LocalDateTime;

public record EncerrarAtendimentoRequest(
        LocalDateTime fim,
        String observacoes
) {
}

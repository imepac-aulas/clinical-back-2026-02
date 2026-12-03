package br.edu.imepac.clinicalapi.atendimento.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record RegistroClinicoResponse(
        UUID id,
        UUID atendimentoId,
        Long autorId,
        LocalDateTime registradoEm,
        String queixaPrincipal,
        String anamnese,
        String exameFisico,
        String avaliacao,
        String conduta
) {
}

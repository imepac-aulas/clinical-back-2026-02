package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

import java.time.LocalDate;
import java.util.UUID;

/** Contrato PacienteResumo publicado pelo MS Administrativo. */
public record PacienteResumoDTO(
        Long id,
        String nome,
        String cpfMascarado,
        LocalDate dataNascimento,
        UUID uuid,
        Boolean ativo
) {}

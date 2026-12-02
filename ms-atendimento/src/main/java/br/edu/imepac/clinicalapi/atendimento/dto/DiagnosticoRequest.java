package br.edu.imepac.clinicalapi.atendimento.dto;

import br.edu.imepac.clinicalapi.atendimento.entities.enums.GravidadeDiagnostico;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/**
 * medicoId é opcional: se não informado, usa o médico do atendimento.
 * É obrigatório informar cid10 ou descricao.
 */
public record DiagnosticoRequest(
        Long medicoId,
        @Pattern(regexp = "^[A-Za-z][0-9]{2}(\\.?[0-9A-Za-z]{1,4})?$", message = "cid10 em formato inválido (ex.: J45 ou J45.0)")
        String cid10,
        String descricao,
        GravidadeDiagnostico gravidade
) {
}

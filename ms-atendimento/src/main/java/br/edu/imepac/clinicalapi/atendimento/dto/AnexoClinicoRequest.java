package br.edu.imepac.clinicalapi.atendimento.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnexoClinicoRequest(
        @NotBlank(message = "nomeArquivo é obrigatório") @Size(max = 255) String nomeArquivo,
        @NotBlank(message = "referenciaArquivo é obrigatória") @Size(max = 500) String referenciaArquivo,
        @Size(max = 100) String tipoConteudo
) {
}

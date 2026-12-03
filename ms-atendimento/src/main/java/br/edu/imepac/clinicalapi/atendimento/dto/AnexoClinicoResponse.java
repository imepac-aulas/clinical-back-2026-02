package br.edu.imepac.clinicalapi.atendimento.dto;

import java.util.UUID;

public record AnexoClinicoResponse(
        UUID id,
        UUID resultadoExameId,
        String nomeArquivo,
        String referenciaArquivo,
        String tipoConteudo
) {
}

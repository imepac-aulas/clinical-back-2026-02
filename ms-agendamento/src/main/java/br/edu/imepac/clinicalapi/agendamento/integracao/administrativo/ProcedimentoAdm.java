package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

import java.math.BigDecimal;

// GET /procedimentos/{id}. tipo = PROCEDIMENTO ou EXAME. a especialidade diz quais médicos podem fazer
public record ProcedimentoAdm(
        Long id,
        String tipo,
        String codigoTuss,
        String nome,
        Integer duracaoMinutos,
        BigDecimal valorBase,
        Boolean ativo,
        EspecialidadeAdm especialidade) {
}

package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

import java.time.LocalDate;

// PacienteConvenioResumo: o convênio do paciente com o número da carteirinha.
// vem de GET /integracao/pacientes/{id}/convenios/vigentes?data=, que já filtra vínculo ativo,
// convênio ativo e carteirinha válida na data
public record VinculoConvenioAdm(
        Long id,
        Long pacienteId,
        ConvenioAdm convenio,
        String numeroCarteirinha,
        LocalDate validade,
        Boolean ativo) {
}

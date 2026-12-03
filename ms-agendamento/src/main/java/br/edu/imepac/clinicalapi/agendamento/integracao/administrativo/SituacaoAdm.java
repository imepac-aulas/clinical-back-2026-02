package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

// GET /integracao/pacientes/{id}/situacao e /integracao/medicos/{id}/situacao.
// sempre 200: quando o id não existe vem existe = false
public record SituacaoAdm(boolean existe, boolean ativo) {
}

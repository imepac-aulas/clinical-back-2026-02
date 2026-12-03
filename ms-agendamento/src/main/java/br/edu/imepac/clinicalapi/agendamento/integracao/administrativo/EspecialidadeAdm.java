package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

// EspecialidadeResumo / EspecialidadeResponse do ms-administrativo (só os campos que o agendamento usa)
public record EspecialidadeAdm(Long id, String nome, Boolean ativo) {
}

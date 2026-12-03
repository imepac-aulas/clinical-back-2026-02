package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

// "Referencia" do ms-administrativo: id + descrição curta de um registro relacionado (médico, sala...)
public record ReferenciaAdm(Long id, String descricao) {
}

package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

/** Resposta de /integracao/{recurso}/{id}/situacao do MS Administrativo. */
public record SituacaoCadastroDTO(Boolean existe, Boolean ativo) {
    public boolean estaDisponivel() {
        return Boolean.TRUE.equals(existe) && Boolean.TRUE.equals(ativo);
    }
}

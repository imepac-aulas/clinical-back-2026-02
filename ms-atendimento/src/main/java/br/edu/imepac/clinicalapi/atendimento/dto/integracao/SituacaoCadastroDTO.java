package br.edu.imepac.clinicalapi.atendimento.dto.integracao;

public record SituacaoCadastroDTO(Boolean existe, Boolean ativo) {
    public boolean estaDisponivel() {
        return Boolean.TRUE.equals(existe) && Boolean.TRUE.equals(ativo);
    }
}

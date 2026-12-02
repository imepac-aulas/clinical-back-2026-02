package br.edu.imepac.clinicalapi.atendimento.entities.enums;

public enum StatusAtendimento {
    EM_ANDAMENTO,
    FINALIZADO,
    CANCELADO;

    public boolean isEncerrado() {
        return this == FINALIZADO || this == CANCELADO;
    }
}

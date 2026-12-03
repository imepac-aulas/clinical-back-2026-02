package br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception;

/** 409 - conflito com o estado atual do recurso (ex.: transição de status inválida, item duplicado). */
public class ConflitoException extends RuntimeException {
    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}

package br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception;

/** 400 - parâmetros da requisição inconsistentes. */
public class RequisicaoInvalidaException extends RuntimeException {
    public RequisicaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}

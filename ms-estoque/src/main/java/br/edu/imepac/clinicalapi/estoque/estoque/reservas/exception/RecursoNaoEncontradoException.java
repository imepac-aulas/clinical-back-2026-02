package br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception;

/** 404 - recurso inexistente. */
public class RecursoNaoEncontradoException extends RuntimeException {
    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}

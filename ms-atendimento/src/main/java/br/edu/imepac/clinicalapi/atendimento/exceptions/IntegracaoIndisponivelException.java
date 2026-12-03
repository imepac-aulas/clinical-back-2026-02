package br.edu.imepac.clinicalapi.atendimento.exceptions;

public class IntegracaoIndisponivelException extends RuntimeException {

    public IntegracaoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}

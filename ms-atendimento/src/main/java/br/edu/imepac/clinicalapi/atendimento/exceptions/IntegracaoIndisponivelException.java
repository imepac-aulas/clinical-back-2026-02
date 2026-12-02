package br.edu.imepac.clinicalapi.atendimento.exceptions;

/** Outro microsserviço fora do ar ou lento demais. Vira HTTP 503. */
public class IntegracaoIndisponivelException extends RuntimeException {

    public IntegracaoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}

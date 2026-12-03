package br.edu.imepac.clinicalapi.agendamento.integracao;

// o outro microsserviço não respondeu (fora do ar, lento demais ou com erro). vira 503 na API
public class IntegracaoIndisponivelException extends RuntimeException {

    public IntegracaoIndisponivelException(String message) {
        super(message);
    }

    public IntegracaoIndisponivelException(String message, Throwable cause) {
        super(message, cause);
    }
}

package br.edu.imepac.clinicalapi.agendamento.exceptions;

public class ConflitoAgendaException extends RuntimeException {

    public ConflitoAgendaException(String mensagem) {
        super(mensagem);
    }
}

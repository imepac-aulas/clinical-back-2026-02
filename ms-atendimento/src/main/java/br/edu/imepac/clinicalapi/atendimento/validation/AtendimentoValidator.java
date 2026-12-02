package br.edu.imepac.clinicalapi.atendimento.validation;

import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusAtendimento;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class AtendimentoValidator {

    /** Registros clínicos, prescrições, diagnósticos etc. só podem ser alterados com o atendimento aberto. */
    public void exigirEmAndamento(Atendimento atendimento) {
        if (atendimento.getStatus() != StatusAtendimento.EM_ANDAMENTO) {
            throw new RegraNegocioException(
                    "Atendimento " + atendimento.getId() + " está " + atendimento.getStatus()
                            + " e não pode mais ser alterado");
        }
    }

    public void exigirNaoCancelado(Atendimento atendimento) {
        if (atendimento.getStatus() == StatusAtendimento.CANCELADO) {
            throw new RegraNegocioException("Atendimento " + atendimento.getId() + " está cancelado");
        }
    }

    public void validarPeriodo(LocalDateTime inicio, LocalDateTime fim) {
        if (fim != null && inicio != null && fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data de fim não pode ser anterior ao início do atendimento");
        }
    }
}

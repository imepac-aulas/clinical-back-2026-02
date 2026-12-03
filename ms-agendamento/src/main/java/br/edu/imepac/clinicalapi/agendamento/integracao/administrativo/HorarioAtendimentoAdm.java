package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

import java.time.LocalDate;
import java.time.LocalTime;

// DisponibilidadeResponse de GET /disponibilidades/agenda?medicoId=&data=: um horário em que o médico atende na data.
// o ms-administrativo já tira os bloqueios (EXCECAO com disponivel = false) e soma os horários extras.
// tipo = DIARIA (repete toda semana) ou EXCECAO (só na data)
public record HorarioAtendimentoAdm(
        Long id,
        String tipo,
        ReferenciaAdm medico,
        ReferenciaAdm sala,
        LocalTime horaInicial,
        LocalTime horaFinal,
        LocalDate data,
        Boolean disponivel,
        Boolean ativo) {

    public Long salaId() {
        return sala == null ? null : sala.id();
    }

    // false só quando o ms-administrativo disser explicitamente que não vale
    public boolean valeParaAtender() {
        return !Boolean.FALSE.equals(disponivel) && !Boolean.FALSE.equals(ativo)
                && horaInicial != null && horaFinal != null && horaFinal.isAfter(horaInicial);
    }

    public boolean cobre(LocalTime inicio, LocalTime fim) {
        return !horaInicial.isAfter(inicio) && !horaFinal.isBefore(fim);
    }
}

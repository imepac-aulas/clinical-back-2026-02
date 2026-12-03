package br.edu.imepac.clinicalapi.agendamento.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// horários livres de um médico em um dia: os horários de atendimento do ms-administrativo, já descontando
// bloqueios, atendimentos marcados e horários que já passaram
public record HorariosLivresResponse(
        Long medicoId,
        LocalDate data,
        int duracaoMinutos,
        boolean agendaAtiva,
        List<Horario> horarios) {

    // salaId: sala da disponibilidade do médico no ms-administrativo
    public record Horario(LocalDateTime inicio, LocalDateTime fim, Long salaId) {
    }
}

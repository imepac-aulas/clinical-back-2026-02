package br.edu.imepac.clinicalapi.agendamento.mapper;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.BloqueioAgendaResponse;
import br.edu.imepac.clinicalapi.agendamento.entities.AgendaMedico;
import br.edu.imepac.clinicalapi.agendamento.entities.BloqueioAgenda;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

// converte a agenda e seus bloqueios em DTO (os horários de atendimento estão no ms-administrativo)
@Component
public class AgendaMedicoMapper {

    public AgendaMedicoResponse toResponse(AgendaMedico agenda) {
        List<BloqueioAgendaResponse> bloqueios = agenda.getBloqueios().stream()
                .sorted(Comparator.comparing(BloqueioAgenda::getInicio))
                .map(this::toBloqueioResponse)
                .toList();
        return new AgendaMedicoResponse(agenda.getId(), agenda.getMedicoId(), agenda.getAtivo(), bloqueios);
    }

    public BloqueioAgendaResponse toBloqueioResponse(BloqueioAgenda b) {
        return new BloqueioAgendaResponse(b.getId(), b.getInicio(), b.getFim(), b.getMotivo());
    }
}

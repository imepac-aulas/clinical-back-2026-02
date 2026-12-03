package br.edu.imepac.clinicalapi.atendimento.mapper;

import br.edu.imepac.clinicalapi.atendimento.dto.AtendimentoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.AtendimentoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import org.springframework.stereotype.Component;

@Component
public class AtendimentoMapper {

    public Atendimento toEntity(AtendimentoRequest req) {
        Atendimento a = new Atendimento();
        a.setItemAgendamentoId(req.itemAgendamentoId());
        a.setMedicoId(req.medicoId());
        a.setProcedimentoId(req.procedimentoId());
        a.setTipo(req.tipo());
        a.setInicio(req.inicio());
        a.setQueixaPrincipal(req.queixaPrincipal());
        a.setObservacoes(req.observacoes());
        return a;
    }

    public AtendimentoResponse toResponse(Atendimento a) {
        return new AtendimentoResponse(a.getId(), a.getProntuario().getId(), a.getPacienteId(),
                a.getItemAgendamentoId(), a.getMedicoId(), a.getProcedimentoId(), a.getTipo(),
                a.getInicio(), a.getFim(), a.getStatus(), a.getQueixaPrincipal(), a.getObservacoes());
    }
}

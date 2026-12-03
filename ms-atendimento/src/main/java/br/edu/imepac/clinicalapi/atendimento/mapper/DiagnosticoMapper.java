package br.edu.imepac.clinicalapi.atendimento.mapper;

import br.edu.imepac.clinicalapi.atendimento.dto.DiagnosticoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.Diagnostico;
import org.springframework.stereotype.Component;

@Component
public class DiagnosticoMapper {

    public DiagnosticoResponse toResponse(Diagnostico d) {
        return new DiagnosticoResponse(d.getId(), d.getAtendimento().getId(), d.getPacienteId(), d.getMedicoId(),
                d.getDataDiagnostico(), d.getCid10(), d.getDescricao(), d.getGravidade());
    }
}

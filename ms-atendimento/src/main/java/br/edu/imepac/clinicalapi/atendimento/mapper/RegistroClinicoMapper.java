package br.edu.imepac.clinicalapi.atendimento.mapper;

import br.edu.imepac.clinicalapi.atendimento.dto.RegistroClinicoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.RegistroClinicoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.RegistroClinico;
import org.springframework.stereotype.Component;

@Component
public class RegistroClinicoMapper {

    public void preencher(RegistroClinico r, RegistroClinicoRequest req) {
        r.setAutorId(req.autorId());
        r.setQueixaPrincipal(req.queixaPrincipal());
        r.setAnamnese(req.anamnese());
        r.setExameFisico(req.exameFisico());
        r.setAvaliacao(req.avaliacao());
        r.setConduta(req.conduta());
    }

    public RegistroClinicoResponse toResponse(RegistroClinico r) {
        return new RegistroClinicoResponse(r.getId(), r.getAtendimento().getId(), r.getAutorId(),
                r.getRegistradoEm(), r.getQueixaPrincipal(), r.getAnamnese(), r.getExameFisico(),
                r.getAvaliacao(), r.getConduta());
    }
}

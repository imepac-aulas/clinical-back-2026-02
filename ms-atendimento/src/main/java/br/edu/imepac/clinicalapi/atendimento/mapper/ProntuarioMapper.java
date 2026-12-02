package br.edu.imepac.clinicalapi.atendimento.mapper;

import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.ProntuarioUpdateRequest;
import br.edu.imepac.clinicalapi.atendimento.entities.Prontuario;
import org.springframework.stereotype.Component;

@Component
public class ProntuarioMapper {

    public Prontuario toEntity(ProntuarioRequest req) {
        Prontuario p = new Prontuario();
        p.setPacienteId(req.pacienteId());
        p.setAlergias(req.alergias());
        p.setMedicamentosEmUso(req.medicamentosEmUso());
        p.setDoencasPreExistentes(req.doencasPreExistentes());
        p.setHistoricoFamiliar(req.historicoFamiliar());
        return p;
    }

    public void atualizar(Prontuario p, ProntuarioUpdateRequest req) {
        p.setAlergias(req.alergias());
        p.setMedicamentosEmUso(req.medicamentosEmUso());
        p.setDoencasPreExistentes(req.doencasPreExistentes());
        p.setHistoricoFamiliar(req.historicoFamiliar());
    }

    public ProntuarioResponse toResponse(Prontuario p) {
        return new ProntuarioResponse(p.getId(), p.getPacienteId(), p.getCriadoEm(), p.getAlergias(),
                p.getMedicamentosEmUso(), p.getDoencasPreExistentes(), p.getHistoricoFamiliar());
    }
}

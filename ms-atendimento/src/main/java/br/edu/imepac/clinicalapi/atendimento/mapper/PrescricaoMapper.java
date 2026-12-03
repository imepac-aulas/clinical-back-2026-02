package br.edu.imepac.clinicalapi.atendimento.mapper;

import br.edu.imepac.clinicalapi.atendimento.dto.ItemPrescricaoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ItemPrescricaoResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.PrescricaoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.ItemPrescricao;
import br.edu.imepac.clinicalapi.atendimento.entities.Prescricao;
import org.springframework.stereotype.Component;

@Component
public class PrescricaoMapper {

    public ItemPrescricao toItem(ItemPrescricaoRequest req) {
        ItemPrescricao i = new ItemPrescricao();
        i.setMedicamento(req.medicamento());
        i.setDosagem(req.dosagem());
        i.setFrequencia(req.frequencia());
        i.setDuracao(req.duracao());
        i.setViaAdministracao(req.viaAdministracao());
        return i;
    }

    public PrescricaoResponse toResponse(Prescricao p) {
        return new PrescricaoResponse(p.getId(), p.getAtendimento().getId(), p.getEmitidaEm(), p.getOrientacoes(),
                p.getItens().stream()
                        .map(i -> new ItemPrescricaoResponse(i.getId(), i.getMedicamento(), i.getDosagem(),
                                i.getFrequencia(), i.getDuracao(), i.getViaAdministracao()))
                        .toList());
    }
}

package br.edu.imepac.clinicalapi.atendimento.mapper;

import br.edu.imepac.clinicalapi.atendimento.dto.ConsumoInsumoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ConsumoInsumoResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.ConsumoInsumo;
import org.springframework.stereotype.Component;

@Component
public class ConsumoInsumoMapper {

    public void preencher(ConsumoInsumo c, ConsumoInsumoRequest req) {
        c.setInsumoId(req.insumoId());
        c.setResponsavelId(req.responsavelId());
        c.setQuantidade(req.quantidade());
        c.setJustificativa(req.justificativa());
    }

    public ConsumoInsumoResponse toResponse(ConsumoInsumo c) {
        return new ConsumoInsumoResponse(c.getId(), c.getAtendimento().getId(), c.getInsumoId(),
                c.getResponsavelId(), c.getQuantidade(), c.getRegistradoEm(), c.getJustificativa());
    }
}

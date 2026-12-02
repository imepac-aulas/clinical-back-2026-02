package br.edu.imepac.clinicalapi.atendimento.mapper;

import br.edu.imepac.clinicalapi.atendimento.dto.ItemSolicitacaoExameRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ItemSolicitacaoExameResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.SolicitacaoExameResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.ItemSolicitacaoExame;
import br.edu.imepac.clinicalapi.atendimento.entities.SolicitacaoExame;
import org.springframework.stereotype.Component;

@Component
public class SolicitacaoExameMapper {

    public ItemSolicitacaoExame toItem(ItemSolicitacaoExameRequest req) {
        ItemSolicitacaoExame i = new ItemSolicitacaoExame();
        i.setProcedimentoId(req.procedimentoId());
        i.setDescricaoExame(req.descricaoExame());
        return i;
    }

    public SolicitacaoExameResponse toResponse(SolicitacaoExame s) {
        return new SolicitacaoExameResponse(s.getId(), s.getAtendimento().getId(),
                s.getDiagnostico() != null ? s.getDiagnostico().getId() : null,
                s.getSolicitadaEm(), s.getIndicacaoClinica(),
                s.getItens().stream()
                        .map(i -> new ItemSolicitacaoExameResponse(i.getId(), i.getProcedimentoId(), i.getDescricaoExame()))
                        .toList());
    }
}

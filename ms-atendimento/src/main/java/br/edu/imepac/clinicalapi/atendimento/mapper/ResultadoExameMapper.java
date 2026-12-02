package br.edu.imepac.clinicalapi.atendimento.mapper;

import br.edu.imepac.clinicalapi.atendimento.dto.AnexoClinicoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.AnexoClinicoResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.ResultadoExameResponse;
import br.edu.imepac.clinicalapi.atendimento.entities.AnexoClinico;
import br.edu.imepac.clinicalapi.atendimento.entities.ResultadoExame;
import org.springframework.stereotype.Component;

@Component
public class ResultadoExameMapper {

    public AnexoClinico toAnexo(AnexoClinicoRequest req) {
        AnexoClinico a = new AnexoClinico();
        a.setNomeArquivo(req.nomeArquivo());
        a.setReferenciaArquivo(req.referenciaArquivo());
        a.setTipoConteudo(req.tipoConteudo());
        return a;
    }

    public AnexoClinicoResponse toResponse(AnexoClinico a) {
        return new AnexoClinicoResponse(a.getId(), a.getResultadoExame().getId(), a.getNomeArquivo(),
                a.getReferenciaArquivo(), a.getTipoConteudo());
    }

    public ResultadoExameResponse toResponse(ResultadoExame r) {
        return new ResultadoExameResponse(r.getId(), r.getAtendimento().getId(),
                r.getResponsavelId(), r.getPublicadoEm(), r.getLaudo(), r.getStatus(),
                r.getAnexos().stream().map(this::toResponse).toList());
    }
}

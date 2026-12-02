package br.edu.imepac.clinicalapi.atendimento.services;

import br.edu.imepac.clinicalapi.atendimento.dto.AnexoClinicoRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.AnexoClinicoResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.ResultadoExameRequest;
import br.edu.imepac.clinicalapi.atendimento.dto.ResultadoExameResponse;
import br.edu.imepac.clinicalapi.atendimento.dto.ResultadoExameUpdateRequest;
import br.edu.imepac.clinicalapi.atendimento.entities.AnexoClinico;
import br.edu.imepac.clinicalapi.atendimento.entities.Atendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.ResultadoExame;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusResultadoExame;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.atendimento.mapper.ResultadoExameMapper;
import br.edu.imepac.clinicalapi.atendimento.repositories.AnexoClinicoRepository;
import br.edu.imepac.clinicalapi.atendimento.repositories.ResultadoExameRepository;
import br.edu.imepac.clinicalapi.atendimento.validation.AtendimentoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Resultados de exame podem ser lançados mesmo após o atendimento ser finalizado
 * (o laudo costuma chegar depois), mas não em atendimentos cancelados.
 * Resultado PUBLICADO não pode mais ser alterado nem excluído.
 */
@Service
@RequiredArgsConstructor
public class ResultadoExameService {

    private final ResultadoExameRepository repository;
    private final AnexoClinicoRepository anexoRepository;
    private final AtendimentoService atendimentoService;
    private final AtendimentoValidator validator;
    private final ResultadoExameMapper mapper;

    @Transactional
    public ResultadoExameResponse criar(UUID atendimentoId, ResultadoExameRequest req) {
        Atendimento atendimento = atendimentoService.buscarEntidade(atendimentoId);
        validator.exigirNaoCancelado(atendimento);

        ResultadoExame r = new ResultadoExame();
        r.setAtendimento(atendimento);
        r.setResponsavelId(req.responsavelId());
        r.setLaudo(req.laudo());

        if (req.anexos() != null) {
            req.anexos().forEach(a -> r.adicionarAnexo(mapper.toAnexo(a)));
        }
        aplicarStatus(r, req.status() != null ? req.status() : StatusResultadoExame.PENDENTE);
        return mapper.toResponse(repository.save(r));
    }

    @Transactional(readOnly = true)
    public List<ResultadoExameResponse> listarPorAtendimento(UUID atendimentoId) {
        atendimentoService.buscarEntidade(atendimentoId);
        return repository.findByAtendimentoId(atendimentoId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ResultadoExameResponse buscar(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public ResultadoExameResponse atualizar(UUID id, ResultadoExameUpdateRequest req) {
        ResultadoExame r = buscarEntidade(id);
        exigirNaoPublicado(r);
        if (req.laudo() != null) {
            r.setLaudo(req.laudo());
        }
        if (req.status() != null) {
            aplicarStatus(r, req.status());
        }
        return mapper.toResponse(r);
    }

    @Transactional
    public ResultadoExameResponse publicar(UUID id) {
        ResultadoExame r = buscarEntidade(id);
        exigirNaoPublicado(r);
        aplicarStatus(r, StatusResultadoExame.PUBLICADO);
        return mapper.toResponse(r);
    }

    @Transactional
    public void excluir(UUID id) {
        ResultadoExame r = buscarEntidade(id);
        exigirNaoPublicado(r);
        repository.delete(r);
    }

    @Transactional
    public AnexoClinicoResponse adicionarAnexo(UUID resultadoId, AnexoClinicoRequest req) {
        ResultadoExame r = buscarEntidade(resultadoId);
        exigirNaoPublicado(r);
        AnexoClinico anexo = mapper.toAnexo(req);
        anexo.setResultadoExame(r);
        return mapper.toResponse(anexoRepository.save(anexo));
    }

    @Transactional
    public void removerAnexo(UUID anexoId) {
        AnexoClinico anexo = anexoRepository.findById(anexoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Anexo clínico", anexoId));
        ResultadoExame r = anexo.getResultadoExame();
        exigirNaoPublicado(r);
        r.getAnexos().remove(anexo);
        anexoRepository.delete(anexo);
    }

    private void aplicarStatus(ResultadoExame r, StatusResultadoExame status) {
        if (status == StatusResultadoExame.PUBLICADO) {
            boolean semLaudo = r.getLaudo() == null || r.getLaudo().isBlank();
            if (semLaudo && r.getAnexos().isEmpty()) {
                throw new RegraNegocioException("Para publicar, o resultado precisa de laudo ou de ao menos um anexo");
            }
            if (r.getPublicadoEm() == null) {
                r.setPublicadoEm(LocalDateTime.now());
            }
        }
        r.setStatus(status);
    }

    private void exigirNaoPublicado(ResultadoExame r) {
        if (r.getStatus() == StatusResultadoExame.PUBLICADO) {
            throw new RegraNegocioException("Resultado de exame já publicado não pode ser alterado");
        }
    }

    private ResultadoExame buscarEntidade(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Resultado de exame", id));
    }
}

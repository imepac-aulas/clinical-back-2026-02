package br.edu.imepac.clinicalapi.atendimento.clients;

import br.edu.imepac.clinicalapi.atendimento.dto.integracao.AtendimentoFinalizadoDTO;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.ConsumoFaturavelDTO;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.FaturamentoAtendimentoDTO;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.InsumoResumoDTO;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.ProcedimentoResumoDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class FinanceiroClient {

    private static final Logger log = LoggerFactory.getLogger(FinanceiroClient.class);

    private final boolean enabled;
    private final String caminho;
    private final int diasVencimento;
    private final RestClient http;
    private final AdministrativoClient administrativo;

    public FinanceiroClient(@Value("${financeiro.enabled:false}") boolean enabled,
                            @Value("${financeiro.url:http://localhost:8084}") String url,
                            @Value("${financeiro.caminho:/api/v1/integracoes/atendimentos/faturamentos}") String caminho,
                            @Value("${financeiro.dias-vencimento:15}") int diasVencimento,
                            AdministrativoClient administrativo,
                            RestClient.Builder builder) {
        this.enabled = enabled;
        this.caminho = caminho;
        this.diasVencimento = diasVencimento;
        this.administrativo = administrativo;
        this.http = builder.clone().baseUrl(url).build();
    }

    public void faturar(AtendimentoFinalizadoDTO dados, List<ConsumoFaturavelDTO> consumos) {
        if (!enabled) {
            return;
        }
        try {
            if (dados.procedimentoId() == null) {
                log.warn("Atendimento {} sem procedimento: faturamento não enviado ao financeiro.", dados.atendimentoId());
                return;
            }
            ProcedimentoResumoDTO procedimento = administrativo.buscarProcedimento(dados.procedimentoId());
            if (procedimento.valorBase() == null) {
                log.warn("Procedimento {} sem valor base: faturamento do atendimento {} não enviado.",
                        dados.procedimentoId(), dados.atendimentoId());
                return;
            }
            boolean exame = "EXAME".equalsIgnoreCase(procedimento.tipo());
            LocalDate competencia = dados.fim().toLocalDate();
            FaturamentoAtendimentoDTO corpo = new FaturamentoAtendimentoDTO(
                    dados.atendimentoId(),
                    dados.pacienteId(),
                    exame ? null : dados.medicoId(),
                    exame ? "EXAME" : "CONSULTA",
                    procedimento.nome() == null ? "Atendimento" : procedimento.nome(),
                    procedimento.valorBase().setScale(2, RoundingMode.HALF_UP),
                    competencia,
                    competencia.plusDays(diasVencimento),
                    montarItens(consumos));
            String token = administrativo.token();
            http.post()
                    .uri(caminho)
                    .headers(h -> h.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(corpo)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            log.warn("Não foi possível enviar o faturamento do atendimento {} ao financeiro: {}",
                    dados.atendimentoId(), e.getMessage());
        }
    }

    private List<FaturamentoAtendimentoDTO.Item> montarItens(List<ConsumoFaturavelDTO> consumos) {
        Map<Long, BigDecimal> agrupado = new LinkedHashMap<>();
        for (ConsumoFaturavelDTO c : consumos) {
            agrupado.merge(c.insumoId(), c.quantidade(), BigDecimal::add);
        }
        List<FaturamentoAtendimentoDTO.Item> itens = new ArrayList<>();
        agrupado.forEach((insumoId, quantidade) -> {
            InsumoResumoDTO insumo = administrativo.buscarInsumo(insumoId);
            BigDecimal custo = insumo.custoUnitario() == null ? BigDecimal.ZERO : insumo.custoUnitario();
            itens.add(new FaturamentoAtendimentoDTO.Item(
                    insumoId,
                    insumo.nome() == null ? "Insumo " + insumoId : insumo.nome(),
                    quantidade.setScale(3, RoundingMode.HALF_UP),
                    custo.setScale(2, RoundingMode.HALF_UP)));
        });
        return itens;
    }
}

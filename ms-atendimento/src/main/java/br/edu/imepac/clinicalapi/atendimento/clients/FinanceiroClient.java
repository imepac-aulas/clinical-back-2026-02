package br.edu.imepac.clinicalapi.atendimento.clients;

import br.edu.imepac.clinicalapi.atendimento.dto.integracao.AtendimentoFinalizadoDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Avisa o financeiro (ms-fatceira) que um atendimento foi finalizado, para faturar.
 * O financeiro ainda não publicou contrato: rota e corpo abaixo são uma proposta a combinar com o grupo.
 * Desligado por padrão: FINANCEIRO_ENABLED=true (e FINANCEIRO_URL, FINANCEIRO_CAMINHO).
 */
@Component
public class FinanceiroClient {

    private static final Logger log = LoggerFactory.getLogger(FinanceiroClient.class);

    private final boolean enabled;
    private final String caminho;
    private final RestClient http;

    public FinanceiroClient(@Value("${financeiro.enabled:false}") boolean enabled,
                            @Value("${financeiro.url:http://localhost:8085}") String url,
                            @Value("${financeiro.caminho:/api/faturamentos}") String caminho,
                            RestClient.Builder builder) {
        this.enabled = enabled;
        this.caminho = caminho;
        this.http = builder.clone().baseUrl(url).build();
    }

    /** Melhor esforço: se o financeiro não responder, só avisa no log e o atendimento continua finalizado. */
    public void notificarFinalizado(AtendimentoFinalizadoDTO dados) {
        if (!enabled) {
            return;
        }
        try {
            http.post().uri(caminho).contentType(MediaType.APPLICATION_JSON).body(dados)
                    .retrieve().toBodilessEntity();
        } catch (RuntimeException e) {
            log.warn("Não foi possível avisar o financeiro sobre o atendimento {}: {}", dados.atendimentoId(), e.getMessage());
        }
    }
}

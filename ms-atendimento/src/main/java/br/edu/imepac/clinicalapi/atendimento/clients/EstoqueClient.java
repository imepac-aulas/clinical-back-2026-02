package br.edu.imepac.clinicalapi.atendimento.clients;

import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Dá baixa no estoque (ms-estoque) quando um insumo é consumido no atendimento.
 * Desligado por padrão (estoque.enabled=false): sem o ms-estoque no ar, o consumo só fica registrado aqui.
 * Para ligar: ESTOQUE_ENABLED=true (e ESTOQUE_URL, se a porta for diferente de 8084).
 *
 * ATENÇÃO: NÃO deixe ligado ainda. O ms-estoque atual não tem a rota abaixo (ele baixa por reserva:
 * POST /api/reservas/{id}/consumir, com ids UUID) e a chamada falharia, impedindo registrar o consumo.
 * Alinhar com o grupo do estoque como o consumo de insumo chega até eles.
 */
@Component
public class EstoqueClient {

    private final boolean enabled;
    private final RestClient http;

    public EstoqueClient(@Value("${estoque.enabled:false}") boolean enabled,
                         @Value("${estoque.url:http://localhost:8084}") String url,
                         RestClient.Builder builder) {
        this.enabled = enabled;
        this.http = builder.baseUrl(url).build();
    }

    public void darBaixa(Long insumoId, BigDecimal quantidade, UUID atendimentoId) {
        if (!enabled) {
            return;
        }
        try {
            // TODO ajustar o caminho/corpo quando o ms-estoque publicar a API
            http.post()
                    .uri("/insumos/{id}/baixa", insumoId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("quantidade", quantidade, "atendimentoId", atendimentoId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw new RegraNegocioException("Estoque recusou a baixa do insumo " + insumoId
                    + " (HTTP " + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            throw new RegraNegocioException("ms-estoque indisponível para dar baixa no insumo " + insumoId);
        }
    }
}

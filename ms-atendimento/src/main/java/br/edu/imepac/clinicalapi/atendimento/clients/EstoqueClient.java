package br.edu.imepac.clinicalapi.atendimento.clients;

import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.UUID;

@Component
public class EstoqueClient {

    private final boolean enabled;
    private final RestClient http;

    public EstoqueClient(@Value("${estoque.enabled:false}") boolean enabled,
                         @Value("${estoque.url:http://localhost:8083}") String url,
                         RestClient.Builder builder) {
        this.enabled = enabled;
        this.http = builder.baseUrl(url).build();
    }

    public void consumirReserva(UUID reservaId) {
        if (!enabled || reservaId == null) {
            return;
        }
        try {
            http.post()
                    .uri("/api/reservas/{id}/consumir", reservaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of())
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw new RegraNegocioException("Estoque recusou o consumo da reserva " + reservaId
                    + " (HTTP " + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            throw new RegraNegocioException("ms-estoque indisponível para consumir a reserva " + reservaId);
        }
    }
}

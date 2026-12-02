package br.edu.imepac.clinicalapi.atendimento.clients;

import br.edu.imepac.clinicalapi.atendimento.dto.integracao.ItemAgendamentoResumoDTO;
import br.edu.imepac.clinicalapi.atendimento.exceptions.IntegracaoIndisponivelException;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.HashMap;
import java.util.Map;

/**
 * Cliente do MS Agendamento (rotas do README deles; ids numéricos).
 * Desligado por padrão: AGENDAMENTO_ENABLED=true (e AGENDAMENTO_URL, padrão http://localhost:8082).
 */
@Component
public class AgendamentoClient {

    private static final Logger log = LoggerFactory.getLogger(AgendamentoClient.class);

    private final boolean enabled;
    private final RestClient http;

    public AgendamentoClient(@Value("${agendamento.enabled:false}") boolean enabled,
                             @Value("${agendamento.url:http://localhost:8082}") String url,
                             RestClient.Builder builder) {
        this.enabled = enabled;
        this.http = builder.clone().baseUrl(url).build();
    }

    /** Busca o item de agendamento. Devolve null se a integração estiver desligada; 422 se não existir. */
    public ItemAgendamentoResumoDTO buscarItem(Long itemId) {
        if (!enabled) {
            return null;
        }
        try {
            return http.get().uri("/api/agendamentos/itens/{id}", itemId)
                    .retrieve().body(ItemAgendamentoResumoDTO.class);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new RegraNegocioException("Item de agendamento " + itemId + " não encontrado no MS Agendamento.");
            }
            throw new IntegracaoIndisponivelException("MS Agendamento respondeu HTTP " + e.getStatusCode().value() + ".");
        } catch (RestClientException e) {
            throw new IntegracaoIndisponivelException("Não foi possível comunicar com o MS Agendamento.");
        }
    }

    /**
     * Confere o item ao iniciar o atendimento. Devolve null se a integração estiver desligada ou se o Agendamento
     * estiver fora do ar (só avisa no log: o atendimento não fica parado). 422 apenas se o item não existir.
     */
    public ItemAgendamentoResumoDTO conferirItem(Long itemId) {
        try {
            return buscarItem(itemId);
        } catch (IntegracaoIndisponivelException e) {
            log.warn("Item de agendamento {} não conferido: {}", itemId, e.getMessage());
            return null;
        }
    }

    /**
     * Marca o agendamento do item como REALIZADO (melhor esforço: se falhar, só avisa no log).
     * O agendamento só aceita REALIZADO a partir de CONFIRMADO, então confirma antes se ainda estiver AGENDADO.
     */
    public void marcarRealizado(Long itemId, Long responsavelId) {
        if (!enabled || itemId == null) {
            return;
        }
        try {
            ItemAgendamentoResumoDTO item = buscarItem(itemId);
            if ("AGENDADO".equals(item.statusAgendamento())) {
                mudarStatus(item.agendamentoId(), "CONFIRMADO", responsavelId);
            }
            mudarStatus(item.agendamentoId(), "REALIZADO", responsavelId);
        } catch (RuntimeException e) {
            log.warn("Não foi possível marcar o item {} como REALIZADO no agendamento: {}", itemId, e.getMessage());
        }
    }

    private void mudarStatus(Long agendamentoId, String novoStatus, Long responsavelId) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("novoStatus", novoStatus);
        corpo.put("responsavelId", responsavelId);
        http.patch().uri("/api/agendamentos/{id}/status", agendamentoId)
                .contentType(MediaType.APPLICATION_JSON).body(corpo)
                .retrieve().toBodilessEntity();
    }
}

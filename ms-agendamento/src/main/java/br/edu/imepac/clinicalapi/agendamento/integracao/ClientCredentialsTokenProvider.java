package br.edu.imepac.clinicalapi.agendamento.integracao;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

// pega no Keycloak o token do ms-agendamento (grant_type=client_credentials) e guarda até perto de vencer.
// o token vale 15 minutos; renovamos 30 segundos antes, pra nenhuma chamada sair com token vencido.
// o contrato do ms-administrativo chama de "ClientCredentialsTokenProvider" a classe que faz isso
@Component
public class ClientCredentialsTokenProvider {

    private static final Logger log = LoggerFactory.getLogger(ClientCredentialsTokenProvider.class);
    private static final Duration MARGEM = Duration.ofSeconds(30);
    private static final ParameterizedTypeReference<Map<String, Object>> JSON =
            new ParameterizedTypeReference<>() {
            };

    private final IntegracaoProperties.Keycloak config;
    private final RestClient restClient;
    private final Clock relogio;

    private String token;
    private Instant venceEm = Instant.MIN;

    public ClientCredentialsTokenProvider(IntegracaoProperties properties, RestClient.Builder builder, Clock relogio) {
        this.config = properties.keycloak();
        this.relogio = relogio;
        int timeoutMs = (int) properties.timeout().toMillis();
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(timeoutMs);
        fabrica.setReadTimeout(timeoutMs);
        this.restClient = builder.requestFactory(fabrica).build();
    }

    // devolve um token válido. synchronized: se várias requisições chegarem juntas, só uma vai ao Keycloak
    public synchronized String token() {
        Instant agora = relogio.instant();
        if (token == null || !agora.isBefore(venceEm)) {
            TokenObtido novo = pedirToken();
            token = novo.accessToken();
            // token de vida muito curta (testes): a margem vira metade da validade
            long margem = Math.min(MARGEM.toSeconds(), novo.expiraEmSegundos() / 2);
            venceEm = agora.plusSeconds(novo.expiraEmSegundos() - margem);
            log.debug("Novo token do Keycloak para o client {} (vale {}s)", config.clientId(), novo.expiraEmSegundos());
        }
        return token;
    }

    // chamado quando o ms-administrativo responde 401: joga fora o token pra pedir outro na próxima chamada
    public synchronized void descartar() {
        token = null;
        venceEm = Instant.MIN;
    }

    // POST no Keycloak. protected pra os testes poderem trocar por uma versão sem rede
    protected TokenObtido pedirToken() {
        if (!config.segredoConfigurado()) {
            throw new IntegracaoIndisponivelException("O segredo do client " + config.clientId()
                    + " no Keycloak não foi configurado. Defina KEYCLOAK_CLIENT_SECRET (o grupo do ms-administrativo passa o valor).");
        }
        MultiValueMap<String, String> formulario = new LinkedMultiValueMap<>();
        formulario.add("grant_type", "client_credentials");
        formulario.add("client_id", config.clientId());
        formulario.add("client_secret", config.clientSecret());

        Map<String, Object> resposta;
        try {
            resposta = restClient.post()
                    .uri(config.tokenUrl())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(formulario)
                    .retrieve()
                    .body(JSON);
        } catch (RestClientResponseException e) {
            // 400/401: client ou segredo errado. o corpo do Keycloak diz o motivo (ex.: unauthorized_client)
            log.error("Keycloak recusou o client {}: {} {}", config.clientId(),
                    e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new IntegracaoIndisponivelException("O Keycloak recusou as credenciais do client "
                    + config.clientId() + " (" + e.getStatusCode().value()
                    + "). Confira KEYCLOAK_CLIENT_ID e KEYCLOAK_CLIENT_SECRET.", e);
        } catch (RestClientException e) {
            throw new IntegracaoIndisponivelException("O Keycloak não respondeu em " + config.tokenUrl() + ".", e);
        }

        Object accessToken = resposta == null ? null : resposta.get("access_token");
        if (accessToken == null) {
            throw new IntegracaoIndisponivelException("O Keycloak respondeu sem access_token.");
        }
        Object expiresIn = resposta.get("expires_in");
        long segundos = expiresIn instanceof Number n ? n.longValue() : 60;
        return new TokenObtido(accessToken.toString(), segundos);
    }

    protected record TokenObtido(String accessToken, long expiraEmSegundos) {
    }
}

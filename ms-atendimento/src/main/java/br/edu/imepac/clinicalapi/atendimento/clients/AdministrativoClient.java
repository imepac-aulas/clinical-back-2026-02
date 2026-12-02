package br.edu.imepac.clinicalapi.atendimento.clients;

import br.edu.imepac.clinicalapi.atendimento.dto.integracao.MedicoResumoDTO;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.PacienteResumoDTO;
import br.edu.imepac.clinicalapi.atendimento.dto.integracao.SituacaoCadastroDTO;
import br.edu.imepac.clinicalapi.atendimento.exceptions.IntegracaoIndisponivelException;
import br.edu.imepac.clinicalapi.atendimento.exceptions.RegraNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;
import java.util.Map;

/**
 * Cliente HTTP do contrato de integração do MS Administrativo.
 * As rotas documentadas recebem ID numérico (Long), não UUID.
 */
@Component
public class AdministrativoClient {

    private static final Logger log = LoggerFactory.getLogger(AdministrativoClient.class);

    private final boolean enabled;
    private final String clientId;
    private final String clientSecret;
    private final String tokenUrl;
    private final RestClient api;
    private final RestClient identity;

    private volatile String accessToken;
    private volatile Instant tokenExpiresAt = Instant.EPOCH;

    public AdministrativoClient(
            @Value("${administrativo.enabled:false}") boolean enabled,
            @Value("${administrativo.url:http://localhost:8081}") String url,
            @Value("${administrativo.keycloak.token-url:http://localhost:8180/realms/clinical/protocol/openid-connect/token}") String tokenUrl,
            @Value("${administrativo.keycloak.client-id:}") String clientId,
            @Value("${administrativo.keycloak.client-secret:}") String clientSecret,
            RestClient.Builder builder) {
        this.enabled = enabled;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.tokenUrl = tokenUrl;
        this.api = builder.clone().baseUrl(url).build();
        this.identity = builder.clone().build();
    }

    /*
     * Os métodos exigir* não fazem nada se a integração estiver desligada. Se o Administrativo estiver fora do ar,
     * o Atendimento segue sem conferir (só avisa no log): ele nunca fica parado por causa de outro setor.
     * Só recusa quando o Administrativo responde que o registro não existe ou está inativo.
     */

    public void exigirPaciente(Long id) {
        if (!enabled) {
            return;
        }
        try {
            if (!situacaoPaciente(id).estaDisponivel()) {
                throw new RegraNegocioException("Paciente " + id + " inexistente ou inativo no MS Administrativo.");
            }
        } catch (IntegracaoIndisponivelException e) {
            log.warn("Paciente {} não conferido: {}", id, e.getMessage());
        }
    }

    public void exigirMedico(Long id) {
        if (!enabled) {
            return;
        }
        try {
            if (!situacaoMedico(id).estaDisponivel()) {
                throw new RegraNegocioException("Médico " + id + " inexistente ou inativo no MS Administrativo.");
            }
        } catch (IntegracaoIndisponivelException e) {
            log.warn("Médico {} não conferido: {}", id, e.getMessage());
        }
    }

    public void exigirProcedimento(Long id) {
        if (!enabled || id == null) {
            return;
        }
        try {
            buscarProcedimento(id);
        } catch (IntegracaoIndisponivelException e) {
            log.warn("Procedimento {} não conferido: {}", id, e.getMessage());
        }
    }

    public PacienteResumoDTO buscarPaciente(Long id) {
        exigirConfiguracao();
        return get("/integracao/pacientes/{id}", PacienteResumoDTO.class, id);
    }

    public SituacaoCadastroDTO situacaoPaciente(Long id) {
        exigirConfiguracao();
        return get("/integracao/pacientes/{id}/situacao", SituacaoCadastroDTO.class, id);
    }

    public MedicoResumoDTO buscarMedico(Long id) {
        exigirConfiguracao();
        return get("/integracao/medicos/{id}", MedicoResumoDTO.class, id);
    }

    public SituacaoCadastroDTO situacaoMedico(Long id) {
        exigirConfiguracao();
        return get("/integracao/medicos/{id}/situacao", SituacaoCadastroDTO.class, id);
    }

    /** O contrato publicado possui GET /procedimentos/{id}; o schema é mantido genérico aqui. */
    public Map buscarProcedimento(Long id) {
        exigirConfiguracao();
        return get("/procedimentos/{id}", Map.class, id);
    }

    private <T> T get(String path, Class<T> responseType, Long id) {
        if (id == null || id <= 0) {
            throw new RegraNegocioException("O ID do MS Administrativo deve ser um número positivo.");
        }
        try {
            return api.get()
                    .uri(path, id)
                    .headers(headers -> headers.setBearerAuth(obterToken()))
                    .retrieve()
                    .body(responseType);
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 404) {
                throw new RegraNegocioException("Registro " + id + " não encontrado no MS Administrativo.");
            }
            if (status >= 500) {
                throw new IntegracaoIndisponivelException("MS Administrativo indisponível (HTTP " + status + ").");
            }
            throw new RegraNegocioException("MS Administrativo respondeu HTTP " + status
                    + " ao consultar o recurso de ID " + id + ".");
        } catch (RestClientException e) {
            throw new IntegracaoIndisponivelException("Não foi possível comunicar com o MS Administrativo.");
        }
    }

    private String obterToken() {
        Instant agora = Instant.now();
        if (accessToken != null && agora.isBefore(tokenExpiresAt.minusSeconds(30))) {
            return accessToken;
        }
        synchronized (this) {
            agora = Instant.now();
            if (accessToken != null && agora.isBefore(tokenExpiresAt.minusSeconds(30))) {
                return accessToken;
            }
            try {
                MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
                form.add("grant_type", "client_credentials");
                form.add("client_id", clientId);
                form.add("client_secret", clientSecret);
                TokenResponse resposta = identity.post()
                        .uri(tokenUrl)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(form)
                        .retrieve()
                        .body(TokenResponse.class);
                if (resposta == null || resposta.access_token() == null
                        || resposta.access_token().isBlank()) {
                    throw new RegraNegocioException("Keycloak não retornou um access_token válido.");
                }
                accessToken = resposta.access_token();
                long validade = resposta.expires_in() == null ? 60 : resposta.expires_in();
                tokenExpiresAt = Instant.now().plusSeconds(Math.max(1, validade));
                return accessToken;
            } catch (RestClientResponseException e) {
                throw new IntegracaoIndisponivelException("Falha ao obter token do Keycloak (HTTP "
                        + e.getStatusCode().value() + "). Confira client credentials e permissões.");
            } catch (RestClientException e) {
                throw new IntegracaoIndisponivelException("Não foi possível obter token no Keycloak.");
            }
        }
    }

    private void exigirConfiguracao() {
        if (!enabled) {
            throw new RegraNegocioException("Integração com MS Administrativo desativada. Configure ADMINISTRATIVO_ENABLED=true.");
        }
        if (clientId.isBlank() || clientSecret.isBlank() || tokenUrl.isBlank()) {
            throw new RegraNegocioException("Configure ADMINISTRATIVO_KEYCLOAK_CLIENT_ID, "
                    + "ADMINISTRATIVO_KEYCLOAK_CLIENT_SECRET e a URL do token.");
        }
    }

    private record TokenResponse(String access_token, Long expires_in) {}
}

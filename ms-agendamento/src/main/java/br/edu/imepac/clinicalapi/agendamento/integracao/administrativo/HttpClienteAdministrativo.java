package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

import br.edu.imepac.clinicalapi.agendamento.integracao.ClientCredentialsTokenProvider;
import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoIndisponivelException;
import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// implementação de verdade: HTTP com o RestClient do Spring, token do Keycloak em toda chamada e tempo limite.
//
// - 2xx  -> lê o JSON
// - 404  -> Optional vazio (o registro não existe)
// - 401  -> pede um token novo e tenta mais uma vez (o token pode ter vencido no meio do caminho)
// - 401 de novo, 403, 5xx, outro código, sem resposta ou demorou demais -> IntegracaoIndisponivelException (503)
@Component
public class HttpClienteAdministrativo implements ClienteAdministrativo {

    private static final Logger log = LoggerFactory.getLogger(HttpClienteAdministrativo.class);

    private static final ParameterizedTypeReference<List<VinculoConvenioAdm>> LISTA_VINCULOS =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<List<HorarioAtendimentoAdm>> LISTA_HORARIOS =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<List<EspecialidadeAdm>> LISTA_ESPECIALIDADES =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;
    private final String baseUrl;

    public HttpClienteAdministrativo(IntegracaoProperties properties, RestClient.Builder builder,
                                     ClientCredentialsTokenProvider tokens) {
        this.baseUrl = properties.administrativo().url();
        int timeoutMs = (int) properties.timeout().toMillis();
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(timeoutMs);
        fabrica.setReadTimeout(timeoutMs);
        this.restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(fabrica)
                .requestInterceptor(new TokenDoKeycloak(tokens))
                .build();
    }

    @Override
    public SituacaoAdm situacaoPaciente(Long pacienteId) {
        return buscar("/integracao/pacientes/{id}/situacao", SituacaoAdm.class,
                pacienteId).orElse(new SituacaoAdm(false, false));
    }

    @Override
    public SituacaoAdm situacaoMedico(Long medicoId) {
        return buscar("/integracao/medicos/{id}/situacao", SituacaoAdm.class,
                medicoId).orElse(new SituacaoAdm(false, false));
    }

    @Override
    public boolean medicoAtende(Long medicoId, Long especialidadeId) {
        return buscar("/integracao/medicos/{id}/atende?especialidadeId={especialidadeId}",
                AtendeAdm.class, medicoId, especialidadeId)
                .map(AtendeAdm::atende)
                .orElse(false);
    }

    @Override
    public Optional<ProcedimentoAdm> procedimento(Long procedimentoId) {
        return buscar("/procedimentos/{id}", ProcedimentoAdm.class, procedimentoId);
    }

    @Override
    public Optional<InsumoAdm> insumo(Long insumoId) {
        return buscar("/insumos/{id}", InsumoAdm.class, insumoId);
    }

    @Override
    public List<VinculoConvenioAdm> conveniosVigentes(Long pacienteId, LocalDate data) {
        return buscar("/integracao/pacientes/{id}/convenios/vigentes?data={data}", LISTA_VINCULOS,
                pacienteId, data.toString()).orElse(List.of());
    }

    @Override
    public List<HorarioAtendimentoAdm> agendaDoMedico(Long medicoId, LocalDate data) {
        return buscar("/disponibilidades/agenda?medicoId={medicoId}&data={data}", LISTA_HORARIOS,
                medicoId, data.toString()).orElse(List.of());
    }

    @Override
    public List<EspecialidadeAdm> especialidades() {
        return buscar("/integracao/especialidades", LISTA_ESPECIALIDADES).orElse(List.of());
    }

    private <T> Optional<T> buscar(String rota, Class<T> tipo, Object... variaveis) {
        return buscar(rota, ParameterizedTypeReference.<T>forType(tipo), variaveis);
    }

    // GET genérico: devolve o corpo, vazio no 404, e transforma qualquer outra falha em 503
    private <T> Optional<T> buscar(String rota, ParameterizedTypeReference<T> tipo, Object... variaveis) {
        try {
            return restClient.get()
                    .uri(rota, variaveis)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange((requisicao, resposta) -> {
                        int status = resposta.getStatusCode().value();
                        if (status == 404) {
                            return Optional.<T>empty();
                        }
                        if (status >= 200 && status < 300) {
                            return Optional.ofNullable(resposta.bodyTo(tipo));
                        }
                        throw falha(status, requisicao.getURI().getPath(), lerCorpo(resposta.getBody()));
                    });
        } catch (IntegracaoIndisponivelException e) {
            throw e;
        } catch (RestClientException e) {
            // não conectou, estourou o tempo ou o JSON veio num formato inesperado
            log.error("Falha ao chamar o ms-administrativo em {}{}: {}", baseUrl, rota, e.getMessage());
            throw new IntegracaoIndisponivelException(
                    "O ms-administrativo não respondeu (" + baseUrl + "). Tente novamente em instantes.", e);
        }
    }

    private IntegracaoIndisponivelException falha(int status, String caminho, String corpo) {
        log.error("ms-administrativo respondeu {} em {}: {}", status, caminho, corpo);
        String mensagem = switch (status) {
            case 401 -> "O ms-administrativo recusou o token do ms-agendamento (401). "
                    + "Confira o Keycloak (KEYCLOAK_TOKEN_URL) e o client.";
            case 403 -> "O client do ms-agendamento não tem permissão para " + caminho
                    + " no ms-administrativo (403). Peça a permissão ao grupo do ms-administrativo.";
            default -> "O ms-administrativo respondeu com o código " + status + " em " + caminho + ".";
        };
        return new IntegracaoIndisponivelException(mensagem);
    }

    private static String lerCorpo(InputStream corpo) {
        try (corpo) {
            String texto = new String(corpo.readAllBytes(), StandardCharsets.UTF_8);
            return texto.length() > 500 ? texto.substring(0, 500) + "..." : texto;
        } catch (IOException | RuntimeException e) {
            return "(sem corpo)";
        }
    }

    // coloca "Authorization: Bearer <token>" em toda chamada. se o ms-administrativo responder 401
    // (token vencido ou revogado), descarta o token, pega outro e repete a chamada uma vez
    static class TokenDoKeycloak implements ClientHttpRequestInterceptor {

        private final ClientCredentialsTokenProvider tokens;

        TokenDoKeycloak(ClientCredentialsTokenProvider tokens) {
            this.tokens = tokens;
        }

        @Override
        public ClientHttpResponse intercept(HttpRequest requisicao, byte[] corpo, ClientHttpRequestExecution execucao)
                throws IOException {
            requisicao.getHeaders().setBearerAuth(tokens.token());
            ClientHttpResponse resposta = execucao.execute(requisicao, corpo);
            if (resposta.getStatusCode().value() != 401) {
                return resposta;
            }
            resposta.close();
            tokens.descartar();
            requisicao.getHeaders().setBearerAuth(tokens.token());
            return execucao.execute(requisicao, corpo);
        }
    }
}

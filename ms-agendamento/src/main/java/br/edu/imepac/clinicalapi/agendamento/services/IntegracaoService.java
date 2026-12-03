package br.edu.imepac.clinicalapi.agendamento.services;

import br.edu.imepac.clinicalapi.agendamento.integracao.ClientCredentialsTokenProvider;
import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoIndisponivelException;
import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoProperties;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.ClienteAdministrativo;
import org.springframework.stereotype.Service;

// ajuda a juntar os microsserviços: mostra a configuração da integração e testa a conexão de verdade
@Service
public class IntegracaoService {

    private final IntegracaoProperties properties;
    private final ClientCredentialsTokenProvider tokens;
    private final ClienteAdministrativo administrativo;

    public IntegracaoService(IntegracaoProperties properties, ClientCredentialsTokenProvider tokens,
                             ClienteAdministrativo administrativo) {
        this.properties = properties;
        this.tokens = tokens;
        this.administrativo = administrativo;
    }

    // o segredo nunca aparece, só se foi configurado ou não
    public Configuracao configuracao() {
        IntegracaoProperties.Keycloak keycloak = properties.keycloak();
        IntegracaoProperties.Eventos eventos = properties.eventos();
        return new Configuracao(properties.administrativo().url(), keycloak.tokenUrl(), keycloak.clientId(),
                keycloak.segredoConfigurado(), eventos.habilitado(), eventos.exchange(), eventos.fila());
    }

    // passo 1: pega um token no Keycloak. passo 2: faz uma chamada simples no ms-administrativo
    public TesteConexao testar() {
        try {
            tokens.descartar();
            tokens.token();
        } catch (IntegracaoIndisponivelException e) {
            return new TesteConexao(false, "Falhou: " + e.getMessage(), false, "Não testado (sem token).");
        }
        try {
            int especialidades = administrativo.especialidades().size();
            return new TesteConexao(true, "OK", true,
                    "OK: GET /integracao/especialidades trouxe " + especialidades + " especialidade(s).");
        } catch (IntegracaoIndisponivelException e) {
            return new TesteConexao(true, "OK", false, "Falhou: " + e.getMessage());
        }
    }

    public record Configuracao(String administrativoUrl, String keycloakTokenUrl, String clientId,
                               boolean segredoConfigurado, boolean eventosHabilitados, String exchange,
                               String fila) {
    }

    public record TesteConexao(boolean tokenOk, String keycloak, boolean administrativoOk, String administrativo) {
    }
}

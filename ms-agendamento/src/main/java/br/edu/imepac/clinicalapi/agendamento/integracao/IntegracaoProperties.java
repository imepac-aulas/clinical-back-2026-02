package br.edu.imepac.clinicalapi.agendamento.integracao;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// configuração da conversa com o ms-administrativo (bloco "integracao" do application.yml).
//
// administrativo: endereço do ms-administrativo (direto ou pelo gateway)
// keycloak:       de onde vem o token e com qual client (client credentials). o segredo vem do .env
// eventos:        fila no RabbitMQ que recebe os avisos de mudança de cadastro (começa desligada)
@ConfigurationProperties(prefix = "integracao")
public record IntegracaoProperties(
        @DefaultValue("3s") Duration timeout,
        Administrativo administrativo,
        Keycloak keycloak,
        Eventos eventos) {

    public IntegracaoProperties {
        if (timeout == null) {
            timeout = Duration.ofSeconds(3);
        }
        if (administrativo == null) {
            administrativo = new Administrativo(null);
        }
        if (keycloak == null) {
            keycloak = new Keycloak(null, null, null);
        }
        if (eventos == null) {
            eventos = new Eventos(false, null, null);
        }
    }

    // url: ex. http://localhost:8081 (direto) ou http://localhost:8080/administrativo (gateway)
    public record Administrativo(String url) {
        public Administrativo {
            if (url == null || url.isBlank()) {
                url = "http://localhost:8081";
            }
            url = url.replaceAll("/+$", "");
        }
    }

    // tokenUrl: .../realms/clinical/protocol/openid-connect/token
    // clientId e clientSecret: o client do ms-agendamento no Keycloak (o grupo do ms-administrativo passa o segredo)
    public record Keycloak(String tokenUrl, String clientId, String clientSecret) {
        public Keycloak {
            if (tokenUrl == null || tokenUrl.isBlank()) {
                tokenUrl = "http://localhost:8180/realms/clinical/protocol/openid-connect/token";
            }
            if (clientId == null || clientId.isBlank()) {
                clientId = "ms-agendamento";
            }
        }

        public boolean segredoConfigurado() {
            return clientSecret != null && !clientSecret.isBlank();
        }
    }

    // habilitado: liga o consumidor de eventos do RabbitMQ
    // exchange: onde o ms-administrativo publica (adm.events, tipo topic)
    // fila: fila própria do ms-agendamento, ligada à exchange com a routing key medico.*
    public record Eventos(boolean habilitado, String exchange, String fila) {
        public Eventos {
            if (exchange == null || exchange.isBlank()) {
                exchange = "adm.events";
            }
            if (fila == null || fila.isBlank()) {
                fila = "ms-agendamento";
            }
        }
    }
}

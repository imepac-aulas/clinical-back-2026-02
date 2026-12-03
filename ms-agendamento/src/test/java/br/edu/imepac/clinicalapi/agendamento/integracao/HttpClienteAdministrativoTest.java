package br.edu.imepac.clinicalapi.agendamento.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.HorarioAtendimentoAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.HttpClienteAdministrativo;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.SituacaoAdm;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

// sobe um servidor HTTP de verdade (o que vem no próprio Java) fingindo ser o Keycloak e o ms-administrativo,
// e testa o HttpClienteAdministrativo de ponta a ponta: token, rotas, JSON e códigos de erro
class HttpClienteAdministrativoTest {

    private HttpServer servidor;
    private String base;
    private final AtomicInteger tokensEmitidos = new AtomicInteger();
    private final List<String> autorizacoes = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean recusarProximaComo401 = false;

    @BeforeEach
    void subirServidorFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        // Keycloak: cada pedido gera um token novo (token-1, token-2...)
        servidor.createContext("/token", troca -> {
            String corpo = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (!corpo.contains("grant_type=client_credentials") || !corpo.contains("client_secret=segredo")) {
                responder(troca, 401, "{\"error\":\"unauthorized_client\"}");
                return;
            }
            responder(troca, 200, "{\"access_token\":\"token-" + tokensEmitidos.incrementAndGet()
                    + "\",\"expires_in\":900,\"token_type\":\"Bearer\"}");
        });
        // ms-administrativo
        servidor.createContext("/", troca -> {
            String auth = troca.getRequestHeaders().getFirst("Authorization");
            autorizacoes.add(auth);
            if (auth == null || !auth.startsWith("Bearer token-") || recusarProximaComo401) {
                recusarProximaComo401 = false;
                responder(troca, 401, "{\"status\":401,\"codigo\":\"ADM-GEN-401\"}");
                return;
            }
            String caminho = troca.getRequestURI().getPath();
            String query = troca.getRequestURI().getQuery();
            switch (caminho) {
                case "/integracao/pacientes/2/situacao" -> responder(troca, 200, "{\"existe\":true,\"ativo\":true}");
                case "/integracao/pacientes/99/situacao" -> responder(troca, 200, "{\"existe\":false,\"ativo\":false}");
                case "/integracao/medicos/1/situacao" -> responder(troca, 403, "{\"status\":403}");
                case "/integracao/medicos/1/atende" -> responder(troca, 200,
                        "{\"atende\":" + "especialidadeId=10".equals(query) + "}");
                case "/procedimentos/5" -> responder(troca, 200, "{\"id\":5,\"nome\":\"Consulta\",\"ativo\":true,"
                        + "\"tipo\":\"PROCEDIMENTO\",\"campoNovo\":\"ignorado\",\"especialidade\":{\"id\":10,\"nome\":\"Cardiologia\"}}");
                case "/disponibilidades/agenda" -> responder(troca, 200, "[{\"id\":3,\"tipo\":\"DIARIA\","
                        + "\"medico\":{\"id\":1,\"descricao\":\"Dra. Maria\"},\"sala\":{\"id\":20,\"descricao\":\"101\"},"
                        + "\"horaInicial\":\"08:00\",\"horaFinal\":\"12:00\",\"diaSemana\":\"SEGUNDA\",\"ativo\":true}]");
                case "/erro" -> responder(troca, 500, "{}");
                default -> responder(troca, 404, "{\"status\":404,\"codigo\":\"ADM-GEN-404\"}");
            }
        });
        servidor.start();
        base = "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @AfterEach
    void derrubarServidor() {
        servidor.stop(0);
    }

    private static void responder(HttpExchange troca, int status, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().add("Content-Type", "application/json");
        troca.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = troca.getResponseBody()) {
            out.write(bytes);
        }
    }

    private HttpClienteAdministrativo cliente(String adm, String segredo) {
        IntegracaoProperties props = new IntegracaoProperties(Duration.ofMillis(800),
                new IntegracaoProperties.Administrativo(adm),
                new IntegracaoProperties.Keycloak(base + "/token", "ms-agendamento", segredo), null);
        ClientCredentialsTokenProvider tokens = new ClientCredentialsTokenProvider(props, RestClient.builder(),
                Clock.systemUTC());
        return new HttpClienteAdministrativo(props, RestClient.builder(), tokens);
    }

    @Test
    void mandaOTokenELeASituacao() {
        HttpClienteAdministrativo cliente = cliente(base, "segredo");

        assertEquals(new SituacaoAdm(true, true), cliente.situacaoPaciente(2L));
        assertEquals(new SituacaoAdm(false, false), cliente.situacaoPaciente(99L));
        // o token foi pedido uma vez só e reaproveitado
        assertEquals(1, tokensEmitidos.get());
        assertEquals(List.of("Bearer token-1", "Bearer token-1"), autorizacoes);
    }

    @Test
    void leProcedimentoAtendeEAgendaIgnorandoCamposQueNaoUsamos() {
        HttpClienteAdministrativo cliente = cliente(base, "segredo");

        assertEquals(10L, cliente.procedimento(5L).orElseThrow().especialidade().id());
        assertTrue(cliente.procedimento(404L).isEmpty());
        assertTrue(cliente.medicoAtende(1L, 10L));
        assertFalse(cliente.medicoAtende(1L, 11L));

        List<HorarioAtendimentoAdm> agenda = cliente.agendaDoMedico(1L, LocalDate.of(2030, 5, 13));
        assertEquals(1, agenda.size());
        assertEquals(LocalTime.of(8, 0), agenda.get(0).horaInicial());
        assertEquals(20L, agenda.get(0).salaId());
    }

    @Test
    void tokenRecusadoUmaVezPedeOutroERepete() {
        HttpClienteAdministrativo cliente = cliente(base, "segredo");
        cliente.situacaoPaciente(2L);
        recusarProximaComo401 = true;

        assertTrue(cliente.situacaoPaciente(2L).existe());
        assertEquals(2, tokensEmitidos.get());
    }

    @Test
    void semPermissaoDa503ComMensagemExplicando() {
        IntegracaoIndisponivelException erro = assertThrows(IntegracaoIndisponivelException.class,
                () -> cliente(base, "segredo").situacaoMedico(1L));
        assertTrue(erro.getMessage().contains("403"));
    }

    @Test
    void segredoErradoOuFaltandoDa503() {
        assertThrows(IntegracaoIndisponivelException.class, () -> cliente(base, "errado").situacaoPaciente(2L));
        IntegracaoIndisponivelException semSegredo = assertThrows(IntegracaoIndisponivelException.class,
                () -> cliente(base, "").situacaoPaciente(2L));
        assertTrue(semSegredo.getMessage().contains("KEYCLOAK_CLIENT_SECRET"));
    }

    @Test
    void administrativoForaDoArDa503() throws IOException {
        int portaLivre;
        try (ServerSocket socket = new ServerSocket(0)) {
            portaLivre = socket.getLocalPort();
        }
        assertThrows(IntegracaoIndisponivelException.class,
                () -> cliente("http://127.0.0.1:" + portaLivre, "segredo").situacaoPaciente(2L));
    }
}

package br.edu.imepac.clinicalapi.agendamento.controllers;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.edu.imepac.clinicalapi.agendamento.config.RelogioConfig;
import br.edu.imepac.clinicalapi.agendamento.dto.HorariosLivresResponse;
import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoIndisponivelException;
import br.edu.imepac.clinicalapi.agendamento.services.AgendaMedicoService;
import br.edu.imepac.clinicalapi.agendamento.services.AgendamentoService;
import br.edu.imepac.clinicalapi.agendamento.services.IntegracaoService;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// testa a camada web (rotas, códigos HTTP e formato do erro) sem banco: os services são simulados com Mockito
@WebMvcTest
@Import(RelogioConfig.class)
class RespostasDeErroDaApiTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AgendamentoService agendamentoService;

    @MockitoBean
    private AgendaMedicoService agendaService;

    @MockitoBean
    private IntegracaoService integracaoService;

    @Test
    void rotaQueNaoExisteDa404NoFormatoPadrao() throws Exception {
        mvc.perform(get("/api/nao-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").exists());
    }

    @Test
    void metodoHttpErradoDa405() throws Exception {
        mvc.perform(put("/api/agendas"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void corpoComCampoObrigatorioFaltandoDa400ComDetalhes() throws Exception {
        mvc.perform(post("/api/agendamentos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"atendenteId\":3,\"itens\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes[*]", org.hamcrest.Matchers.hasItem(containsString("pacienteId"))));
    }

    @Test
    void regraDeNegocioDa422() throws Exception {
        when(agendamentoService.buscarPorId(anyLong())).thenThrow(new RegraNegocioException("regra violada"));

        mvc.perform(get("/api/agendamentos/1"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem").value("regra violada"));
    }

    @Test
    void outroMicrosservicoForaDoArDa503() throws Exception {
        when(agendamentoService.buscarPorId(anyLong()))
                .thenThrow(new IntegracaoIndisponivelException("o ms-administrativo não respondeu"));

        mvc.perform(get("/api/agendamentos/1"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void restricaoDeHorarioDoBancoDa409ComMensagemClara() throws Exception {
        when(agendamentoService.buscarPorId(anyLong())).thenThrow(new DataIntegrityViolationException("erro",
                new SQLException("conflicting key value violates exclusion constraint \"ex_item_sem_conflito\"")));

        mvc.perform(get("/api/agendamentos/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("O médico já possui atendimento nesse horário."));
    }

    @Test
    void erroInesperadoDa500SemExporDetalhesInternos() throws Exception {
        when(agendamentoService.buscarPorId(anyLong())).thenThrow(new IllegalStateException("segredo interno"));

        mvc.perform(get("/api/agendamentos/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensagem", org.hamcrest.Matchers.not(containsString("segredo"))));
    }

    @Test
    void horariosLivresValidaOsParametros() throws Exception {
        when(agendaService.horariosLivres(anyLong(), any(), anyInt()))
                .thenReturn(new HorariosLivresResponse(1L, LocalDate.of(2030, 5, 13), 30, true, List.of()));

        mvc.perform(get("/api/agendas/medico/1/horarios-livres").param("data", "2030-05-13"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duracaoMinutos").value(30));
        mvc.perform(get("/api/agendas/medico/1/horarios-livres"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/agendas/medico/1/horarios-livres").param("data", "13/05/2030"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/agendas/medico/1/horarios-livres").param("data", "2030-05-13").param("duracao", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes[0]").value("duracao deve ser de no mínimo 5 minutos"));
    }

    @Test
    void mostraAConfiguracaoDaIntegracaoSemOSegredo() throws Exception {
        when(integracaoService.configuracao()).thenReturn(new IntegracaoService.Configuracao(
                "http://localhost:8081", "http://localhost:8180/realms/clinical/protocol/openid-connect/token",
                "ms-agendamento", true, false, "adm.events", "ms-agendamento"));

        mvc.perform(get("/api/integracoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.administrativoUrl").value("http://localhost:8081"))
                .andExpect(jsonPath("$.segredoConfigurado").value(true))
                .andExpect(jsonPath("$.clientSecret").doesNotExist());
    }

    @Test
    void testeDeConexaoSempreResponde200ComOResultado() throws Exception {
        when(integracaoService.testar()).thenReturn(
                new IntegracaoService.TesteConexao(false, "Falhou: Keycloak fora do ar", false, "Não testado (sem token)."));

        mvc.perform(get("/api/integracoes/teste"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenOk").value(false));
    }

    @Test
    void frontEndEmOutraOrigemPodeChamarAApi() throws Exception {
        mvc.perform(options("/api/agendamentos")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Access-Control-Allow-Origin"));
    }
}

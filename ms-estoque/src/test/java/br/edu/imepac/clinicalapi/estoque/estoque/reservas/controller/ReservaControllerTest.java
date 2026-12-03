package br.edu.imepac.clinicalapi.estoque.estoque.reservas.controller;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemIndisponivel;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.ConflitoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.EstoqueIndisponivelException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.ReservasExceptionHandler;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.service.ReservaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservaControllerTest {

    @Mock
    private ReservaService reservaService;

    private MockMvc mockMvc;

    private final UUID reservaId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ReservaController(reservaService))
                .setControllerAdvice(new ReservasExceptionHandler())
                .build();
    }

    private String corpoValido() {
        return """
                {
                  "agendamentoId": "%s",
                  "solicitanteId": "%s",
                  "kitProcedimentoId": "%s",
                  "quantidade": 1
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
    }

    @Test
    void postReservasRetorna201NoFormatoDoContrato() throws Exception {
        when(reservaService.criar(any())).thenReturn(
                new ReservaResponse(reservaId, StatusReserva.CONFIRMADA, "Materiais reservados com sucesso"));

        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(corpoValido()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reservaId").value(reservaId.toString()))
                .andExpect(jsonPath("$.status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.mensagem").value("Materiais reservados com sucesso"));
    }

    @Test
    void postReservasSemCamposObrigatoriosRetorna400() throws Exception {
        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        verify(reservaService, never()).criar(any());
    }

    @Test
    void postReservasComQuantidadeZeroRetorna400() throws Exception {
        String corpo = corpoValido().replace("\"quantidade\": 1", "\"quantidade\": 0");

        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void estoqueInsuficienteRetorna409ComDetalhes() throws Exception {
        when(reservaService.criar(any())).thenThrow(new EstoqueIndisponivelException(
                List.of(new ItemIndisponivel(UUID.randomUUID(), new BigDecimal("6"), new BigDecimal("2")))));

        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(corpoValido()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detalhes.length()").value(1));
    }

    @Test
    void consumirSemCorpoFunciona() throws Exception {
        when(reservaService.consumir(eq(reservaId), any())).thenReturn(
                new ReservaResponse(reservaId, StatusReserva.CONSUMIDA, "Materiais consumidos com sucesso"));

        mockMvc.perform(post("/api/reservas/{id}/consumir", reservaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONSUMIDA"));
    }

    @Test
    void cancelarReservaInexistenteRetorna404() throws Exception {
        when(reservaService.cancelar(reservaId)).thenThrow(new RecursoNaoEncontradoException("Reserva não encontrada"));

        mockMvc.perform(post("/api/reservas/{id}/cancelar", reservaId))
                .andExpect(status().isNotFound());
    }

    @Test
    void confirmarReservaCanceladaRetorna409() throws Exception {
        when(reservaService.confirmar(reservaId)).thenThrow(new ConflitoException("status inválido"));

        mockMvc.perform(post("/api/reservas/{id}/confirmar", reservaId))
                .andExpect(status().isConflict());
    }

    @Test
    void idMalFormadoRetorna400() throws Exception {
        mockMvc.perform(post("/api/reservas/{id}/cancelar", "nao-e-uuid"))
                .andExpect(status().isBadRequest());
    }
}

package br.edu.imepac.clinicalapi.agendamento.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.edu.imepac.clinicalapi.agendamento.dto.ComposicaoPrecoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.InsumoPrevistoRequest;
import br.edu.imepac.clinicalapi.agendamento.entities.ComposicaoPreco;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

class PrecoServiceTest {

    private final PrecoService service = new PrecoService(Clock.systemDefaultZone());

    @Test
    void calculaValoresComAcrescimosECobertura() {
        InsumoPrevistoRequest insumo = new InsumoPrevistoRequest(
                1L, "un", new BigDecimal("2"), new BigDecimal("15.50"));
        ComposicaoPrecoRequest request = new ComposicaoPrecoRequest(
                null, null, null,
                new BigDecimal("200.00"),
                new BigDecimal("10"),
                new BigDecimal("20"),
                new BigDecimal("80"),
                List.of(insumo));

        ComposicaoPreco resultado = service.calcular(request);

        assertEquals(new BigDecimal("257.20"), resultado.getValorTotal());
        assertEquals(new BigDecimal("205.76"), resultado.getValorConvenio());
        assertEquals(new BigDecimal("51.44"), resultado.getValorPaciente());
        assertEquals(1, resultado.getInsumosPrevistos().size());
    }

    @Test
    void semConvenioOPacientePagaTudo() {
        ComposicaoPrecoRequest request = new ComposicaoPrecoRequest(
                null, null, null, new BigDecimal("150"), null, null, null, null);

        ComposicaoPreco resultado = service.calcular(request);

        assertEquals(new BigDecimal("150.00"), resultado.getValorTotal());
        assertEquals(new BigDecimal("0.00"), resultado.getValorConvenio());
        assertEquals(new BigDecimal("150.00"), resultado.getValorPaciente());
    }

    @Test
    void coberturaTotalFazOPacientePagarZero() {
        ComposicaoPrecoRequest request = new ComposicaoPrecoRequest(
                null, null, null, new BigDecimal("99.99"), null, null, new BigDecimal("100"), null);

        ComposicaoPreco resultado = service.calcular(request);

        assertEquals(new BigDecimal("99.99"), resultado.getValorConvenio());
        assertEquals(new BigDecimal("0.00"), resultado.getValorPaciente());
    }
}

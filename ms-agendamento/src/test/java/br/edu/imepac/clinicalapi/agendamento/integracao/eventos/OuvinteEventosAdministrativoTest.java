package br.edu.imepac.clinicalapi.agendamento.integracao.eventos;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.imepac.clinicalapi.agendamento.support.Cenario;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

// chama o ouvinte direto, como o RabbitMQ faria, sem precisar do RabbitMQ no ar
class OuvinteEventosAdministrativoTest {

    private final Cenario c = new Cenario();
    private final OuvinteEventosAdministrativo ouvinte = new OuvinteEventosAdministrativo(c.agendas);

    private EnvelopeEvento evento(String tipo, Long medicoId) {
        return new EnvelopeEvento(UUID.randomUUID().toString(), tipo, 1, Instant.now(), "ms-administrativo",
                medicoId, List.of("ativo"), Map.of("id", medicoId, "ativo", false));
    }

    @Test
    void medicoInativadoDesativaAAgenda() {
        Long agendaId = c.agendaComHorario(c.medico).id();

        ouvinte.receber(evento("medico.inativado", c.medico));

        assertFalse(c.agendas.buscarPorId(agendaId).ativo());
    }

    @Test
    void outrosEventosEEventoIncompletoNaoMudamNada() {
        Long agendaId = c.agendaComHorario(c.medico).id();

        ouvinte.receber(evento("medico.atualizado", c.medico));
        ouvinte.receber(evento("medico.inativado", 99L));
        assertDoesNotThrow(() -> ouvinte.receber(evento(null, c.medico)));

        assertTrue(c.agendas.buscarPorId(agendaId).ativo());
    }
}

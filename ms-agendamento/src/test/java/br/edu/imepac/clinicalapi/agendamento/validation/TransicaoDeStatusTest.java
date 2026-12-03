package br.edu.imepac.clinicalapi.agendamento.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import org.junit.jupiter.api.Test;

class TransicaoDeStatusTest {

    @Test
    void agendadoPodeSerConfirmadoOuCancelado() {
        assertTrue(TransicaoDeStatus.permitida(StatusAgendamento.AGENDADO, StatusAgendamento.CONFIRMADO));
        assertTrue(TransicaoDeStatus.permitida(StatusAgendamento.AGENDADO, StatusAgendamento.CANCELADO));
        assertFalse(TransicaoDeStatus.permitida(StatusAgendamento.AGENDADO, StatusAgendamento.REALIZADO));
        assertFalse(TransicaoDeStatus.permitida(StatusAgendamento.AGENDADO, StatusAgendamento.FALTOU));
    }

    @Test
    void confirmadoPodeSerRealizadoFaltouOuCancelado() {
        assertTrue(TransicaoDeStatus.permitida(StatusAgendamento.CONFIRMADO, StatusAgendamento.REALIZADO));
        assertTrue(TransicaoDeStatus.permitida(StatusAgendamento.CONFIRMADO, StatusAgendamento.FALTOU));
        assertTrue(TransicaoDeStatus.permitida(StatusAgendamento.CONFIRMADO, StatusAgendamento.CANCELADO));
        assertFalse(TransicaoDeStatus.permitida(StatusAgendamento.CONFIRMADO, StatusAgendamento.AGENDADO));
    }

    @Test
    void estadosFinaisNaoMudamMais() {
        for (StatusAgendamento final_ : new StatusAgendamento[] {
                StatusAgendamento.CANCELADO, StatusAgendamento.REALIZADO, StatusAgendamento.FALTOU}) {
            assertFalse(TransicaoDeStatus.agendamentoAberto(final_));
            for (StatusAgendamento destino : StatusAgendamento.values()) {
                assertFalse(TransicaoDeStatus.permitida(final_, destino));
            }
        }
    }

    @Test
    void somenteItensAgendadosOuConfirmadosEstaoAtivos() {
        assertTrue(TransicaoDeStatus.itemAtivo(StatusItemAgendamento.AGENDADO));
        assertTrue(TransicaoDeStatus.itemAtivo(StatusItemAgendamento.CONFIRMADO));
        assertFalse(TransicaoDeStatus.itemAtivo(StatusItemAgendamento.CANCELADO));
        assertFalse(TransicaoDeStatus.itemAtivo(StatusItemAgendamento.REALIZADO));
        assertFalse(TransicaoDeStatus.itemAtivo(StatusItemAgendamento.FALTOU));
    }
}

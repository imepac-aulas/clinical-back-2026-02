package br.edu.imepac.clinicalapi.agendamento.validation;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class TransicaoDeStatus {

    private static final Map<StatusAgendamento, Set<StatusAgendamento>> PERMITIDAS =
            new EnumMap<>(StatusAgendamento.class);

    // AGENDADO vai pra CONFIRMADO ou CANCELADO. CONFIRMADO vai pra REALIZADO, FALTOU ou CANCELADO.
    // CANCELADO, REALIZADO e FALTOU não mudam mais.
    static {
        PERMITIDAS.put(StatusAgendamento.AGENDADO,
                EnumSet.of(StatusAgendamento.CONFIRMADO, StatusAgendamento.CANCELADO));
        PERMITIDAS.put(StatusAgendamento.CONFIRMADO,
                EnumSet.of(StatusAgendamento.REALIZADO, StatusAgendamento.FALTOU, StatusAgendamento.CANCELADO));
        PERMITIDAS.put(StatusAgendamento.CANCELADO, EnumSet.noneOf(StatusAgendamento.class));
        PERMITIDAS.put(StatusAgendamento.REALIZADO, EnumSet.noneOf(StatusAgendamento.class));
        PERMITIDAS.put(StatusAgendamento.FALTOU, EnumSet.noneOf(StatusAgendamento.class));
    }

    private TransicaoDeStatus() {
    }

    public static boolean permitida(StatusAgendamento de, StatusAgendamento para) {
        return PERMITIDAS.get(de).contains(para);
    }

    public static boolean agendamentoAberto(StatusAgendamento status) {
        return status == StatusAgendamento.AGENDADO || status == StatusAgendamento.CONFIRMADO;
    }

    public static boolean itemAtivo(StatusItemAgendamento status) {
        return status == StatusItemAgendamento.AGENDADO || status == StatusItemAgendamento.CONFIRMADO;
    }
}

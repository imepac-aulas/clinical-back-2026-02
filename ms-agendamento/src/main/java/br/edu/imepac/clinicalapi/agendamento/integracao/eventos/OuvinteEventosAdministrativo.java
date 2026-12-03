package br.edu.imepac.clinicalapi.agendamento.integracao.eventos;

import br.edu.imepac.clinicalapi.agendamento.services.AgendaMedicoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// recebe os eventos de médico do ms-administrativo.
// - medico.inativado / medico.removido: desativa a agenda do médico (ninguém mais marca com ele)
// - os outros: só registra no log. os horários do médico são lidos na hora do agendamento, então não há cópia pra atualizar
//
// a entrega é "pelo menos uma vez": o mesmo evento pode chegar duas vezes. desativar uma agenda já desativada
// não muda nada, então não precisamos guardar os eventoId já processados
@Component
@ConditionalOnProperty(prefix = "integracao.eventos", name = "habilitado", havingValue = "true")
public class OuvinteEventosAdministrativo {

    private static final Logger log = LoggerFactory.getLogger(OuvinteEventosAdministrativo.class);

    private final AgendaMedicoService agendaService;

    public OuvinteEventosAdministrativo(AgendaMedicoService agendaService) {
        this.agendaService = agendaService;
    }

    @RabbitListener(queues = "${integracao.eventos.fila}")
    public void receber(EnvelopeEvento evento) {
        if (evento == null || evento.tipo() == null || evento.agregadoId() == null) {
            log.warn("Evento do ms-administrativo sem tipo ou agregadoId, ignorado: {}", evento);
            return;
        }
        switch (evento.tipo()) {
            case "medico.inativado", "medico.removido" -> {
                boolean mudou = agendaService.desativarPorMedico(evento.agregadoId(), evento.tipo());
                log.info("Evento {} ({}) do médico {}: agenda {}", evento.tipo(), evento.eventoId(),
                        evento.agregadoId(), mudou ? "desativada" : "já estava desativada ou não existe");
            }
            default -> log.debug("Evento {} do médico {} recebido, nada a fazer", evento.tipo(), evento.agregadoId());
        }
    }
}

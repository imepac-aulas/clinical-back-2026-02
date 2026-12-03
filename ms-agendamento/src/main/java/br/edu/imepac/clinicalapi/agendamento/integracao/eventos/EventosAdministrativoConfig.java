package br.edu.imepac.clinicalapi.agendamento.integracao.eventos;

import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// liga a fila do ms-agendamento à exchange do ms-administrativo. só existe com INTEGRACAO_EVENTOS=true
// (precisa do RabbitMQ no ar). o Spring cria a fila e a ligação sozinho na primeira conexão.
//
// routing key medico.*: medico.criado, medico.atualizado, medico.inativado, medico.reativado, medico.removido
@Configuration
@ConditionalOnProperty(prefix = "integracao.eventos", name = "habilitado", havingValue = "true")
public class EventosAdministrativoConfig {

    public static final String EVENTOS_DE_MEDICO = "medico.*";

    // mesma declaração do ms-administrativo (topic, durável). se for diferente, o RabbitMQ recusa
    @Bean
    public TopicExchange exchangeAdministrativo(IntegracaoProperties properties) {
        return new TopicExchange(properties.eventos().exchange(), true, false);
    }

    @Bean
    public Queue filaAgendamento(IntegracaoProperties properties) {
        return QueueBuilder.durable(properties.eventos().fila()).build();
    }

    @Bean
    public Binding filaRecebeEventosDeMedico(Queue filaAgendamento, TopicExchange exchangeAdministrativo) {
        return BindingBuilder.bind(filaAgendamento).to(exchangeAdministrativo).with(EVENTOS_DE_MEDICO);
    }

    // os eventos chegam em JSON; o mesmo ObjectMapper do Spring lê datas (ocorridoEm) sem configuração extra
    @Bean
    public MessageConverter conversorJson(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}

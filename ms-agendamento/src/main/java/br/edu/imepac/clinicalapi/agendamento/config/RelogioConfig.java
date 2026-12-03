package br.edu.imepac.clinicalapi.agendamento.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// "agora" do sistema sempre no fuso da clínica, mesmo que o servidor (ou o container do Docker) esteja em UTC.
// sem isso, num servidor em UTC, um horário de 10h em Brasília seria visto como 3 horas no passado.
// os services pedem o Clock em vez de chamar LocalDateTime.now() direto, o que também facilita os testes
@Configuration
public class RelogioConfig {

    @Bean
    public Clock relogio(@Value("${agendamento.fuso-horario:America/Sao_Paulo}") String fusoHorario) {
        return Clock.system(ZoneId.of(fusoHorario));
    }
}

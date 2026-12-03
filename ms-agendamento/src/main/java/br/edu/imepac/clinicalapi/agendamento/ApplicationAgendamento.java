package br.edu.imepac.clinicalapi.agendamento;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan // lê o bloco "integracao" do application.yml (IntegracaoProperties)
public class ApplicationAgendamento {

    public static void main(String[] args) {
        SpringApplication.run(ApplicationAgendamento.class, args);
    }
}

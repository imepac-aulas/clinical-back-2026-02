package br.edu.imepac.clinicalapi.estoque.estoque.reservas.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(ReservaProperties.class)
public class ReservasModuleConfig {
}

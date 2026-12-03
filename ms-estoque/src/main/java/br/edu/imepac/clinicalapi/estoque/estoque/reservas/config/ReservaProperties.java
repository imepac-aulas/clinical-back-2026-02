package br.edu.imepac.clinicalapi.estoque.estoque.reservas.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "estoque.reserva")
@Getter
@Setter
public class ReservaProperties {

    /** Minutos até uma reserva PENDENTE (não confirmada) expirar. */
    private long pendenteMinutos = 30;

    /** Horas, a partir da confirmação, até uma reserva CONFIRMADA não consumida expirar. */
    private long confirmadaHoras = 72;
}

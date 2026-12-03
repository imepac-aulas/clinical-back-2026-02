package br.edu.imepac.clinicalapi.atendimento.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "MS Atendimento",
                version = "1.0",
                description = """
            Documentação do Microsserviço de Atendimento.

            Fluxo básico: criar **prontuário** → iniciar **atendimento** → registrar
            registros clínicos, diagnósticos, prescrições, solicitações de exame e insumos →
            **finalizar** o atendimento → lançar e **publicar** resultados de exame.
            """
        )
)
public class OpenApiConfig {
}

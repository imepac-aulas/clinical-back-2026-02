package br.edu.imepac.clinicalapi.estoque.estoque;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages="br.edu.imepac.clinicalapi.estoque")
@org.springframework.data.jpa.repository.config.EnableJpaRepositories("br.edu.imepac.clinicalapi.estoque")
@org.springframework.boot.autoconfigure.domain.EntityScan("br.edu.imepac.clinicalapi.estoque")
public class EstoqueApplication {

    public static void main(String[] args) {
        SpringApplication.run(EstoqueApplication.class, args);
    }
}

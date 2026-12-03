package br.edu.imepac.clinicalapi.agendamento.controllers;

import br.edu.imepac.clinicalapi.agendamento.services.IntegracaoService;
import br.edu.imepac.clinicalapi.agendamento.services.IntegracaoService.Configuracao;
import br.edu.imepac.clinicalapi.agendamento.services.IntegracaoService.TesteConexao;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// mostra pra onde o agendamento está apontando e testa a conexão com o Keycloak e o ms-administrativo
@RestController
@RequestMapping("/api/integracoes")
public class IntegracaoController {

    private final IntegracaoService service;

    public IntegracaoController(IntegracaoService service) {
        this.service = service;
    }

    @GetMapping
    public Configuracao configuracao() {
        return service.configuracao();
    }

    // sempre 200: o resultado de cada passo vem no corpo
    @GetMapping("/teste")
    public TesteConexao testar() {
        return service.testar();
    }
}

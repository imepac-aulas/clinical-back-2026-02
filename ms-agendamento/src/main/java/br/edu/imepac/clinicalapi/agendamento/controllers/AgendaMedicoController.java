package br.edu.imepac.clinicalapi.agendamento.controllers;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.AgendaMedicoStatusRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.BloqueioAgendaRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.HorariosLivresResponse;
import br.edu.imepac.clinicalapi.agendamento.services.AgendaMedicoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// rotas da agenda do médico: liga/desliga, bloqueios e horários livres (lógica no AgendaMedicoService).
// os horários de atendimento do médico são cadastrados no ms-administrativo (/disponibilidades)
@RestController
@RequestMapping("/api/agendas")
public class AgendaMedicoController {

    private final AgendaMedicoService service;

    public AgendaMedicoController(AgendaMedicoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AgendaMedicoResponse criar(@Valid @RequestBody AgendaMedicoRequest request) {
        return service.criar(request);
    }

    @GetMapping
    public List<AgendaMedicoResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public AgendaMedicoResponse buscarPorId(@PathVariable("id") Long id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/medico/{medicoId}")
    public AgendaMedicoResponse buscarPorMedico(@PathVariable("medicoId") Long medicoId) {
        return service.buscarPorMedico(medicoId);
    }

    // ex.: GET /api/agendas/medico/1/horarios-livres?data=2030-05-13&duracao=30
    @GetMapping("/medico/{medicoId}/horarios-livres")
    public HorariosLivresResponse horariosLivres(
            @PathVariable("medicoId") Long medicoId,
            @RequestParam("data") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(name = "duracao", defaultValue = "30")
            @Min(value = 5, message = "duracao deve ser de no mínimo 5 minutos")
            @Max(value = 480, message = "duracao deve ser de no máximo 480 minutos") Integer duracao) {
        return service.horariosLivres(medicoId, data, duracao);
    }

    @PatchMapping("/{id}/ativo")
    public AgendaMedicoResponse alterarAtivo(@PathVariable("id") Long id,
                                             @Valid @RequestBody AgendaMedicoStatusRequest request) {
        return service.alterarAtivo(id, request.ativo());
    }

    @PostMapping("/{id}/bloqueios")
    @ResponseStatus(HttpStatus.CREATED)
    public AgendaMedicoResponse adicionarBloqueio(@PathVariable("id") Long id,
                                                  @Valid @RequestBody BloqueioAgendaRequest request) {
        return service.adicionarBloqueio(id, request);
    }

    @DeleteMapping("/{id}/bloqueios/{bloqueioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removerBloqueio(@PathVariable("id") Long id,
                                @PathVariable("bloqueioId") Long bloqueioId) {
        service.removerBloqueio(id, bloqueioId);
    }
}

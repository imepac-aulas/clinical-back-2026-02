package br.edu.imepac.clinicalapi.agendamento.integracao.eventos;

import java.time.Instant;
import java.util.List;
import java.util.Map;

// formato de todo evento que o ms-administrativo publica na exchange adm.events (asyncapi-administrativo.yaml).
// tipo = routing key (ex.: medico.inativado). agregadoId = id do médico/paciente/...
// dados = o mesmo "Resumo" da API /integracao (aqui fica como mapa, porque muda de evento pra evento)
public record EnvelopeEvento(
        String eventoId,
        String tipo,
        Integer versao,
        Instant ocorridoEm,
        String origem,
        Long agregadoId,
        List<String> camposAlterados,
        Map<String, Object> dados) {
}

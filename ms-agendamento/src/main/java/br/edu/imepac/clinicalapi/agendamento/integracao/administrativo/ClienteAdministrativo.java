package br.edu.imepac.clinicalapi.agendamento.integracao.administrativo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// tudo que o ms-agendamento pergunta ao ms-administrativo, com as rotas do contrato deles (openapi-administrativo.yaml).
// é uma interface pra que os testes usem uma versão falsa, sem rede (support/AdministrativoFalso).
//
// todas as chamadas levam o token do Keycloak. se o ms-administrativo (ou o Keycloak) não responder,
// ou recusar o token, os métodos lançam IntegracaoIndisponivelException (503 na nossa API)
public interface ClienteAdministrativo {

    // GET /integracao/pacientes/{id}/situacao
    SituacaoAdm situacaoPaciente(Long pacienteId);

    // GET /integracao/medicos/{id}/situacao
    SituacaoAdm situacaoMedico(Long medicoId);

    // GET /integracao/medicos/{id}/atende?especialidadeId=  (false se o médico não existe, está inativo ou não atende)
    boolean medicoAtende(Long medicoId, Long especialidadeId);

    // GET /procedimentos/{id}  (vazio quando 404)
    Optional<ProcedimentoAdm> procedimento(Long procedimentoId);

    // GET /insumos/{id}  (vazio quando 404)
    Optional<InsumoAdm> insumo(Long insumoId);

    // GET /integracao/pacientes/{id}/convenios/vigentes?data=  (lista vazia quando o paciente não existe)
    List<VinculoConvenioAdm> conveniosVigentes(Long pacienteId, LocalDate data);

    // GET /disponibilidades/agenda?medicoId=&data=  horários em que o médico atende na data
    List<HorarioAtendimentoAdm> agendaDoMedico(Long medicoId, LocalDate data);

    // GET /integracao/especialidades  (usado só no teste de conexão, GET /api/integracoes/teste)
    List<EspecialidadeAdm> especialidades();
}

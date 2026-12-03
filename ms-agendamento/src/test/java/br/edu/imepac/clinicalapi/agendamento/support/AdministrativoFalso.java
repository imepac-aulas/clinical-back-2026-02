package br.edu.imepac.clinicalapi.agendamento.support;

import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoIndisponivelException;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.ClienteAdministrativo;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.ConvenioAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.EspecialidadeAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.HorarioAtendimentoAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.InsumoAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.ProcedimentoAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.ReferenciaAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.SituacaoAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.VinculoConvenioAdm;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// ms-administrativo de mentira, em memória, pra testar as regras sem rede.
// já vem com os mesmos cadastros usados nos testes:
//   paciente 2 (ativo), médico 1 (ativo, especialidade 10 = Clínica Geral), procedimento 5 (especialidade 10),
//   insumo 7, convênio 4 vinculado ao paciente 2 com a carteirinha "123" (sem validade)
// e os testes mudam o que precisarem (inativar, tirar o convênio, cadastrar horário...)
public class AdministrativoFalso implements ClienteAdministrativo {

    public final Map<Long, Boolean> pacientes = new HashMap<>(Map.of(2L, true));
    public final Map<Long, Boolean> medicos = new HashMap<>(Map.of(1L, true));
    // médico -> especialidades que ele atende
    public final Map<Long, Set<Long>> especialidadesDoMedico = new HashMap<>(Map.of(1L, Set.of(10L)));
    public final Map<Long, ProcedimentoAdm> procedimentos = new HashMap<>(Map.of(5L, procedimento(5L, 10L, true)));
    public final Map<Long, InsumoAdm> insumos = new HashMap<>(Map.of(7L, insumo(7L, true)));
    public final List<VinculoConvenioAdm> vinculos = new ArrayList<>(List.of(vinculo(2L, 4L, "123", null)));
    // horários semanais: médico -> dia da semana -> horários (o "GET /disponibilidades/agenda" monta a lista do dia)
    public final Map<Long, Map<DayOfWeek, List<HorarioAtendimentoAdm>>> horarios = new HashMap<>();

    // todas as chamadas feitas, pra conferir nos testes (ex.: "situacaoPaciente 2")
    public final List<String> chamadas = new ArrayList<>();
    public boolean foraDoAr = false;

    public static ProcedimentoAdm procedimento(Long id, Long especialidadeId, boolean ativo) {
        return new ProcedimentoAdm(id, "PROCEDIMENTO", "10101012", "Consulta " + id, 30, new BigDecimal("150.00"),
                ativo, new EspecialidadeAdm(especialidadeId, "Especialidade " + especialidadeId, true));
    }

    public static InsumoAdm insumo(Long id, boolean ativo) {
        return new InsumoAdm(id, "INS-" + id, "Insumo " + id, "un", new BigDecimal("10.00"), ativo);
    }

    public static VinculoConvenioAdm vinculo(Long pacienteId, Long convenioId, String carteirinha, LocalDate validade) {
        return new VinculoConvenioAdm(convenioId * 100, pacienteId,
                new ConvenioAdm(convenioId, "Convênio " + convenioId, "123456", true), carteirinha, validade, true);
    }

    // cadastra um horário semanal do médico (como uma disponibilidade DIARIA do ms-administrativo)
    public void atende(Long medicoId, DayOfWeek dia, LocalTime inicio, LocalTime fim, Long salaId) {
        horarios.computeIfAbsent(medicoId, m -> new HashMap<>())
                .computeIfAbsent(dia, d -> new ArrayList<>())
                .add(new HorarioAtendimentoAdm(null, "DIARIA", new ReferenciaAdm(medicoId, "Médico " + medicoId),
                        new ReferenciaAdm(salaId, "Sala " + salaId), inicio, fim, null, true, true));
    }

    private void chamada(String descricao) {
        if (foraDoAr) {
            throw new IntegracaoIndisponivelException("O ms-administrativo não respondeu (teste).");
        }
        chamadas.add(descricao);
    }

    @Override
    public SituacaoAdm situacaoPaciente(Long pacienteId) {
        chamada("situacaoPaciente " + pacienteId);
        Boolean ativo = pacientes.get(pacienteId);
        return new SituacaoAdm(ativo != null, Boolean.TRUE.equals(ativo));
    }

    @Override
    public SituacaoAdm situacaoMedico(Long medicoId) {
        chamada("situacaoMedico " + medicoId);
        Boolean ativo = medicos.get(medicoId);
        return new SituacaoAdm(ativo != null, Boolean.TRUE.equals(ativo));
    }

    @Override
    public boolean medicoAtende(Long medicoId, Long especialidadeId) {
        chamada("medicoAtende " + medicoId + " " + especialidadeId);
        return Boolean.TRUE.equals(medicos.get(medicoId))
                && especialidadesDoMedico.getOrDefault(medicoId, Set.of()).contains(especialidadeId);
    }

    @Override
    public Optional<ProcedimentoAdm> procedimento(Long procedimentoId) {
        chamada("procedimento " + procedimentoId);
        return Optional.ofNullable(procedimentos.get(procedimentoId));
    }

    @Override
    public Optional<InsumoAdm> insumo(Long insumoId) {
        chamada("insumo " + insumoId);
        return Optional.ofNullable(insumos.get(insumoId));
    }

    @Override
    public List<VinculoConvenioAdm> conveniosVigentes(Long pacienteId, LocalDate data) {
        chamada("conveniosVigentes " + pacienteId + " " + data);
        return vinculos.stream()
                .filter(v -> v.pacienteId().equals(pacienteId) && Boolean.TRUE.equals(v.ativo()))
                .filter(v -> v.validade() == null || !v.validade().isBefore(data))
                .toList();
    }

    @Override
    public List<HorarioAtendimentoAdm> agendaDoMedico(Long medicoId, LocalDate data) {
        chamada("agendaDoMedico " + medicoId + " " + data);
        return horarios.getOrDefault(medicoId, Map.of()).getOrDefault(data.getDayOfWeek(), List.of());
    }

    @Override
    public List<EspecialidadeAdm> especialidades() {
        chamada("especialidades");
        return List.of(new EspecialidadeAdm(10L, "Clínica Geral", true));
    }
}

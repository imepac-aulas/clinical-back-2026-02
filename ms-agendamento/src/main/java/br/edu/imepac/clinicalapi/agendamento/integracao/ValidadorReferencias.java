package br.edu.imepac.clinicalapi.agendamento.integracao;

import br.edu.imepac.clinicalapi.agendamento.exceptions.RegraNegocioException;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.ClienteAdministrativo;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.EspecialidadeAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.InsumoAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.ProcedimentoAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.SituacaoAdm;
import br.edu.imepac.clinicalapi.agendamento.integracao.administrativo.VinculoConvenioAdm;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.TreeSet;
import org.springframework.stereotype.Component;

// confere no ms-administrativo os cadastros que o agendamento usa (paciente, médico, procedimento, insumo, convênio).
// o ms-administrativo é o dono desses dados; aqui guardamos só os ids.
//
// - id que não existe ou cadastro inativo -> RegraNegocioException (422), nada é salvo
// - ms-administrativo/Keycloak fora do ar -> IntegracaoIndisponivelException (503), lançada pelo ClienteAdministrativo
//
// atendente/responsável: o ms-administrativo não libera a consulta de funcionários para outros serviços,
// então esses ids continuam sem conferência (veja o README)
@Component
public class ValidadorReferencias {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ClienteAdministrativo administrativo;

    public ValidadorReferencias(ClienteAdministrativo administrativo) {
        this.administrativo = administrativo;
    }

    public void exigirPaciente(Long pacienteId) {
        exigirAtivo("Paciente", pacienteId, administrativo.situacaoPaciente(pacienteId));
    }

    public void exigirMedico(Long medicoId) {
        exigirAtivo("Médico", medicoId, administrativo.situacaoMedico(medicoId));
    }

    public void exigirMedicos(Collection<Long> medicoIds) {
        semRepetir(medicoIds).forEach(this::exigirMedico);
    }

    // o procedimento precisa existir, estar ativo e ser de uma especialidade que o médico atende
    public ProcedimentoAdm exigirProcedimento(Long procedimentoId, Long medicoId) {
        ProcedimentoAdm procedimento = administrativo.procedimento(procedimentoId)
                .orElseThrow(() -> new RegraNegocioException(
                        "Procedimento " + procedimentoId + " não encontrado no ms-administrativo."));
        if (Boolean.FALSE.equals(procedimento.ativo())) {
            throw new RegraNegocioException("Procedimento " + procedimentoId + " está inativo no ms-administrativo.");
        }
        EspecialidadeAdm especialidade = procedimento.especialidade();
        if (especialidade != null && especialidade.id() != null
                && !administrativo.medicoAtende(medicoId, especialidade.id())) {
            throw new RegraNegocioException("O médico " + medicoId + " não atende a especialidade "
                    + nomeOuId(especialidade) + ", exigida pelo procedimento " + procedimentoId
                    + (procedimento.nome() == null ? "" : " (" + procedimento.nome() + ")") + ".");
        }
        return procedimento;
    }

    public void exigirInsumos(Collection<Long> insumoIds) {
        for (Long insumoId : semRepetir(insumoIds)) {
            InsumoAdm insumo = administrativo.insumo(insumoId)
                    .orElseThrow(() -> new RegraNegocioException(
                            "Insumo " + insumoId + " não encontrado no ms-administrativo."));
            if (Boolean.FALSE.equals(insumo.ativo())) {
                throw new RegraNegocioException("Insumo " + insumoId + " está inativo no ms-administrativo.");
            }
        }
    }

    // o paciente precisa ter o convênio vigente (vínculo ativo, convênio ativo e carteirinha válida)
    // em cada dia de atendimento. devolve o número da carteirinha cadastrado no ms-administrativo:
    // se a recepção não informou, usamos o do cadastro; se informou um diferente, recusamos
    public String exigirConvenioVigente(Long pacienteId, Long convenioId, String carteirinhaInformada,
                                        Collection<LocalDate> datasDosAtendimentos) {
        String carteirinha = null;
        for (LocalDate data : new TreeSet<>(datasDosAtendimentos)) {
            VinculoConvenioAdm vinculo = administrativo.conveniosVigentes(pacienteId, data).stream()
                    .filter(v -> v.convenio() != null && convenioId.equals(v.convenio().id()))
                    .findFirst()
                    .orElseThrow(() -> new RegraNegocioException("O paciente " + pacienteId
                            + " não tem o convênio " + convenioId + " vigente em " + data.format(DATA)
                            + " (confira o vínculo e a validade da carteirinha no ms-administrativo)."));
            carteirinha = vinculo.numeroCarteirinha();
        }
        if (isBlank(carteirinhaInformada)) {
            return carteirinha;
        }
        if (carteirinha != null && !carteirinha.trim().equals(carteirinhaInformada.trim())) {
            throw new RegraNegocioException("A carteirinha informada (" + carteirinhaInformada.trim()
                    + ") não é a cadastrada no ms-administrativo para o convênio " + convenioId + ".");
        }
        return carteirinhaInformada.trim();
    }

    private void exigirAtivo(String nome, Long id, SituacaoAdm situacao) {
        if (situacao == null || !situacao.existe()) {
            throw new RegraNegocioException(nome + " " + id + " não encontrado no ms-administrativo.");
        }
        if (!situacao.ativo()) {
            throw new RegraNegocioException(nome + " " + id + " está inativo no ms-administrativo.");
        }
    }

    private static LinkedHashSet<Long> semRepetir(Collection<Long> ids) {
        LinkedHashSet<Long> unicos = new LinkedHashSet<>();
        ids.stream().filter(Objects::nonNull).forEach(unicos::add);
        return unicos;
    }

    private static String nomeOuId(EspecialidadeAdm especialidade) {
        return especialidade.nome() == null ? String.valueOf(especialidade.id()) : especialidade.nome();
    }

    private static boolean isBlank(String texto) {
        return texto == null || texto.isBlank();
    }
}

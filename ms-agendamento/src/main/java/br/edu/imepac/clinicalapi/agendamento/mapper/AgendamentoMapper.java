package br.edu.imepac.clinicalapi.agendamento.mapper;

import br.edu.imepac.clinicalapi.agendamento.dto.AgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ComposicaoPrecoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.HistoricoAgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.InsumoPrevistoResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoDetalheResponse;
import br.edu.imepac.clinicalapi.agendamento.dto.ItemAgendamentoResponse;
import br.edu.imepac.clinicalapi.agendamento.entities.Agendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.ComposicaoPreco;
import br.edu.imepac.clinicalapi.agendamento.entities.HistoricoAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.InsumoPrevisto;
import br.edu.imepac.clinicalapi.agendamento.entities.ItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

// converte entidade em DTO. roda dentro da transação do service por causa das listas lazy
@Component
public class AgendamentoMapper {

    public AgendamentoResponse toResponse(Agendamento agendamento) {
        List<ItemAgendamentoResponse> itens = agendamento.getItens().stream()
                .sorted(Comparator.comparing(ItemAgendamento::getInicio))
                .map(this::toItemResponse)
                .toList();

        List<HistoricoAgendamentoResponse> historico = agendamento.getHistorico().stream()
                .sorted(Comparator.comparing(HistoricoAgendamento::getDataHora))
                .map(this::toHistoricoResponse)
                .toList();

        // soma só os itens que não foram cancelados
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        BigDecimal paciente = BigDecimal.ZERO.setScale(2);
        BigDecimal convenio = BigDecimal.ZERO.setScale(2);
        for (ItemAgendamento item : agendamento.getItens()) {
            ComposicaoPreco preco = item.getComposicaoPreco();
            if (preco != null && item.getStatus() != StatusItemAgendamento.CANCELADO) {
                total = total.add(valor(preco.getValorTotal()));
                paciente = paciente.add(valor(preco.getValorPaciente()));
                convenio = convenio.add(valor(preco.getValorConvenio()));
            }
        }

        return new AgendamentoResponse(
                agendamento.getId(),
                agendamento.getPacienteId(),
                agendamento.getAtendenteId(),
                agendamento.getConvenioId(),
                agendamento.getNumeroCarteirinha(),
                agendamento.getCriadoEm(),
                agendamento.getStatus(),
                agendamento.getObservacoes(),
                total,
                paciente,
                convenio,
                itens,
                historico);
    }

    public ItemAgendamentoResponse toItemResponse(ItemAgendamento item) {
        return new ItemAgendamentoResponse(
                item.getId(),
                item.getMedicoId(),
                item.getProcedimentoId(),
                item.getInicio(),
                item.getFim(),
                item.getSalaId(),
                item.getStatus(),
                toComposicaoResponse(item.getComposicaoPreco()));
    }

    public ItemAgendamentoDetalheResponse toItemDetalheResponse(ItemAgendamento item) {
        Agendamento agendamento = item.getAgendamento();
        return new ItemAgendamentoDetalheResponse(
                item.getId(),
                agendamento.getId(),
                agendamento.getStatus(),
                agendamento.getPacienteId(),
                agendamento.getAtendenteId(),
                agendamento.getConvenioId(),
                agendamento.getNumeroCarteirinha(),
                item.getMedicoId(),
                item.getProcedimentoId(),
                item.getInicio(),
                item.getFim(),
                item.getSalaId(),
                item.getStatus(),
                toComposicaoResponse(item.getComposicaoPreco()));
    }

    public HistoricoAgendamentoResponse toHistoricoResponse(HistoricoAgendamento historico) {
        return new HistoricoAgendamentoResponse(
                historico.getId(),
                historico.getResponsavelId(),
                historico.getDataHora(),
                historico.getStatusAnterior(),
                historico.getStatusNovo(),
                historico.getMotivo());
    }

    public ComposicaoPrecoResponse toComposicaoResponse(ComposicaoPreco preco) {
        if (preco == null) {
            return null;
        }
        List<InsumoPrevistoResponse> insumos = preco.getInsumosPrevistos().stream()
                .map(this::toInsumoResponse)
                .toList();
        return new ComposicaoPrecoResponse(
                preco.getId(),
                preco.getCalculadoEm(),
                preco.getCustoMedicoVigenteId(),
                preco.getPoliticaPrecoId(),
                preco.getCoberturaProcedimentoId(),
                preco.getCustoMedico(),
                preco.getPercentualAcrescimoMedico(),
                preco.getPercentualAcrescimoInsumos(),
                preco.getPercentualCobertura(),
                preco.getValorTotal(),
                preco.getValorPaciente(),
                preco.getValorConvenio(),
                insumos);
    }

    public InsumoPrevistoResponse toInsumoResponse(InsumoPrevisto insumo) {
        return new InsumoPrevistoResponse(
                insumo.getId(),
                insumo.getInsumoId(),
                insumo.getUnidadeMedida(),
                insumo.getQuantidade(),
                insumo.getCustoUnitario());
    }

    private BigDecimal valor(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}

package br.edu.imepac.clinicalapi.agendamento.services;

import br.edu.imepac.clinicalapi.agendamento.dto.ComposicaoPrecoRequest;
import br.edu.imepac.clinicalapi.agendamento.dto.InsumoPrevistoRequest;
import br.edu.imepac.clinicalapi.agendamento.entities.ComposicaoPreco;
import br.edu.imepac.clinicalapi.agendamento.entities.InsumoPrevisto;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class PrecoService {

    private static final BigDecimal CEM = new BigDecimal("100");

    private final Clock relogio;

    public PrecoService(Clock relogio) {
        this.relogio = relogio;
    }

    // a fórmula ainda não foi confirmada com o professor:
    // médico = custoMedico + acréscimo do médico; insumos = soma(quantidade * custo) + acréscimo dos insumos.
    // o convênio paga a % de cobertura do total e o paciente paga o resto.
    public ComposicaoPreco calcular(ComposicaoPrecoRequest request) {
        BigDecimal custoMedico = nuloParaZero(request.custoMedico());
        BigDecimal pctMedico = nuloParaZero(request.percentualAcrescimoMedico());
        BigDecimal pctInsumos = nuloParaZero(request.percentualAcrescimoInsumos());
        BigDecimal pctCobertura = nuloParaZero(request.percentualCobertura());

        ComposicaoPreco composicao = new ComposicaoPreco();
        composicao.setCalculadoEm(LocalDateTime.now(relogio));
        composicao.setCustoMedicoVigenteId(request.custoMedicoVigenteId());
        composicao.setPoliticaPrecoId(request.politicaPrecoId());
        composicao.setCoberturaProcedimentoId(request.coberturaProcedimentoId());
        composicao.setCustoMedico(duasCasas(custoMedico));
        composicao.setPercentualAcrescimoMedico(duasCasas(pctMedico));
        composicao.setPercentualAcrescimoInsumos(duasCasas(pctInsumos));
        composicao.setPercentualCobertura(duasCasas(pctCobertura));

        BigDecimal totalInsumos = BigDecimal.ZERO;
        if (request.insumos() != null) {
            for (InsumoPrevistoRequest dto : request.insumos()) {
                InsumoPrevisto insumo = new InsumoPrevisto();
                insumo.setInsumoId(dto.insumoId());
                insumo.setUnidadeMedida(dto.unidadeMedida());
                insumo.setQuantidade(dto.quantidade());
                insumo.setCustoUnitario(duasCasas(dto.custoUnitario()));
                composicao.adicionarInsumo(insumo);
                totalInsumos = totalInsumos.add(dto.quantidade().multiply(dto.custoUnitario()));
            }
        }

        BigDecimal medicoAjustado = aplicarAcrescimo(custoMedico, pctMedico);
        BigDecimal insumosAjustados = aplicarAcrescimo(totalInsumos, pctInsumos);
        BigDecimal valorTotal = medicoAjustado.add(insumosAjustados);
        BigDecimal valorConvenio = valorTotal.multiply(pctCobertura).divide(CEM, 2, RoundingMode.HALF_UP);
        BigDecimal valorPaciente = valorTotal.subtract(valorConvenio);

        composicao.setValorTotal(valorTotal);
        composicao.setValorConvenio(valorConvenio);
        composicao.setValorPaciente(valorPaciente);
        return composicao;
    }

    private BigDecimal aplicarAcrescimo(BigDecimal base, BigDecimal percentual) {
        return base.multiply(CEM.add(percentual)).divide(CEM, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal duasCasas(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nuloParaZero(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }
}

package br.edu.imepac.clinicalapi.estoque.estoque.reservas.service;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.config.ReservaProperties;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ConsumirReservaRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemIndisponivel;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaDetalheResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaRequest;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ReservaResponse;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.AlocacaoReservaLote;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemKit;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ItemReserva;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.KitProcedimento;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity.ReservaEstoque;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.ConflitoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.EstoqueIndisponivelException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RecursoNaoEncontradoException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception.RegraNegocioException;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration.EstoqueGateway;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.integration.EstoqueGateway.AlocacaoLote;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.ItemKitRepository;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.KitProcedimentoRepository;
import br.edu.imepac.clinicalapi.estoque.estoque.reservas.repository.ReservaEstoqueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ciclo de vida das reservas: PENDENTE -> CONFIRMADA -> CONSUMIDA, ou CANCELADA / EXPIRADA.
 * <ul>
 *   <li>Reservar bloqueia o saldo (via EstoqueGateway) mas NÃO baixa o estoque físico.</li>
 *   <li>Cancelar/expirar libera o bloqueio; consumir dá baixa física uma única vez.</li>
 *   <li>Confirmar, cancelar e consumir são idempotentes: repetir a chamada não repete a baixa/liberação.</li>
 *   <li>Reserva parcial nunca é criada: ou todos os itens são reservados, ou nenhum.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReservaService {

    private final ReservaEstoqueRepository reservaRepository;
    private final KitProcedimentoRepository kitRepository;
    private final ItemKitRepository itemKitRepository;
    private final EstoqueGateway estoqueGateway;
    private final ReservaProperties properties;

    // ------------------------------------------------------------------ criar

    @Transactional
    public ReservaResponse criar(ReservaRequest request) {
        if (!reservaRepository.findByAgendamentoIdOrderByCriadaEmDesc(request.agendamentoId()).isEmpty()) throw new ConflitoException("Agendamento já possui reserva");
        KitProcedimento kit = kitRepository.findById(request.kitProcedimentoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Kit de procedimento não encontrado: " + request.kitProcedimentoId()));
        if (!Boolean.TRUE.equals(kit.getAtivo())) {
            throw new RegraNegocioException("O kit informado está desativado");
        }

        List<ItemKit> itensKit = itemKitRepository.findByKitProcedimentoId(kit.getId());
        if (itensKit.isEmpty()) {
            throw new RegraNegocioException("O kit não possui itens");
        }

        // Quantidade total necessária por produto = quantidade do item x quantidade de kits
        BigDecimal multiplicador = BigDecimal.valueOf(request.quantidade());
        Map<UUID, BigDecimal> necessidades = new java.util.TreeMap<>();
        for (ItemKit item : itensKit) {
            necessidades.merge(item.getProdutoId(), item.getQuantidade().multiply(multiplicador), BigDecimal::add);
        }

        // 1) Consulta de disponibilidade de TODOS os itens antes de bloquear qualquer coisa (sem reserva parcial)
        List<ItemIndisponivel> faltas = new ArrayList<>();
        for (Map.Entry<UUID, BigDecimal> e : necessidades.entrySet()) {
            try { if (e.getValue().intValueExact() <= 0) throw new ArithmeticException(); } catch (ArithmeticException ex) { throw new RegraNegocioException("Quantidade total inválida"); }
            BigDecimal saldo = estoqueGateway.consultarSaldoDisponivel(e.getKey());
            if (saldo.compareTo(e.getValue()) < 0) {
                faltas.add(new ItemIndisponivel(e.getKey(), e.getValue(), saldo));
            }
        }
        if (!faltas.isEmpty()) {
            throw new EstoqueIndisponivelException(faltas);
        }

        // 2) Monta a reserva e aloca por lote (o módulo 2 bloqueia o saldo de forma atômica/concorrente)
        LocalDateTime agora = LocalDateTime.now();
        ReservaEstoque reserva = new ReservaEstoque();
        reserva.setAgendamentoId(request.agendamentoId());
        reserva.setSolicitanteId(request.solicitanteId());
        reserva.setCriadaEm(agora);
        reserva.setExpiraEm(agora.plusMinutes(properties.getPendenteMinutos()));
        reserva.setStatus(StatusReserva.PENDENTE);

        List<AlocacaoLote> bloqueios = new ArrayList<>();
        try {
            for (Map.Entry<UUID, BigDecimal> e : necessidades.entrySet()) {
                List<AlocacaoLote> lotes = estoqueGateway.bloquearPorLote(e.getKey(), e.getValue());
                bloqueios.addAll(lotes); // registra já, para que a compensação cubra este produto também

                BigDecimal somaAlocada = lotes.stream()
                        .map(AlocacaoLote::quantidade)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (somaAlocada.compareTo(e.getValue()) != 0) {
                    throw new IllegalStateException("O estoque alocou " + somaAlocada + " do produto "
                            + e.getKey() + ", mas eram necessários " + e.getValue());
                }

                ItemReserva itemReserva = new ItemReserva();
                itemReserva.setProdutoId(e.getKey());
                itemReserva.setQuantidade(e.getValue());
                for (AlocacaoLote lote : lotes) {
                    AlocacaoReservaLote alocacao = new AlocacaoReservaLote();
                    alocacao.setLoteEstoqueId(lote.loteEstoqueId());
                    alocacao.setQuantidadeAlocada(lote.quantidade());
                    itemReserva.adicionarAlocacao(alocacao);
                }
                reserva.adicionarItem(itemReserva);
            }
            reserva = reservaRepository.save(reserva);
        } catch (RuntimeException ex) {
            compensar(bloqueios);
            throw ex;
        }

        // 3) Confirmação automática (padrão), conforme o exemplo do contrato externo
        boolean confirmar = request.confirmarAutomaticamente() == null || request.confirmarAutomaticamente();
        if (confirmar) {
            marcarConfirmada(reserva);
            reserva = reservaRepository.save(reserva);
            return resposta(reserva, "Materiais reservados com sucesso");
        }
        return resposta(reserva, "Reserva criada e aguardando confirmação");
    }

    // -------------------------------------------------------------- consultar

    @Transactional(readOnly = true)
    public ReservaDetalheResponse buscar(UUID id) {
        return ReservaDetalheResponse.from(reservaRepository.findById(id)
                .orElseThrow(() -> naoEncontrada(id)));
    }

    @Transactional(readOnly = true)
    public List<ReservaDetalheResponse> listar(UUID agendamentoId, StatusReserva status) {
        List<ReservaEstoque> reservas;
        if (agendamentoId != null && status != null) {
            reservas = reservaRepository.findByAgendamentoIdAndStatusOrderByCriadaEmDesc(agendamentoId, status);
        } else if (agendamentoId != null) {
            reservas = reservaRepository.findByAgendamentoIdOrderByCriadaEmDesc(agendamentoId);
        } else if (status != null) {
            reservas = reservaRepository.findByStatusOrderByCriadaEmDesc(status);
        } else {
            reservas = reservaRepository.findAllByOrderByCriadaEmDesc();
        }
        return reservas.stream().map(ReservaDetalheResponse::from).toList();
    }

    // -------------------------------------------------------------- confirmar

    @Transactional
    public ReservaResponse confirmar(UUID id) {
        ReservaEstoque reserva = buscarComLock(id);
        if ((reserva.getStatus() == StatusReserva.PENDENTE || reserva.getStatus() == StatusReserva.CONFIRMADA) && !reserva.getExpiraEm().isAfter(LocalDateTime.now())) throw new ConflitoException("Reserva expirada");
        switch (reserva.getStatus()) {
            case CONFIRMADA:
                return resposta(reserva, "Reserva já estava confirmada");
            case PENDENTE:
                marcarConfirmada(reserva);
                reservaRepository.save(reserva);
                return resposta(reserva, "Reserva confirmada com sucesso");
            default:
                throw new ConflitoException("Não é possível confirmar uma reserva com status " + reserva.getStatus());
        }
    }

    // --------------------------------------------------------------- cancelar

    @Transactional
    public ReservaResponse cancelar(UUID id) {
        ReservaEstoque reserva = buscarComLock(id);
        switch (reserva.getStatus()) {
            case CANCELADA:
                return resposta(reserva, "Reserva já estava cancelada");
            case PENDENTE:
            case CONFIRMADA:
                liberarAlocacoes(reserva);
                reserva.setStatus(StatusReserva.CANCELADA);
                reservaRepository.save(reserva);
                return resposta(reserva, "Reserva cancelada e materiais liberados");
            default:
                throw new ConflitoException("Não é possível cancelar uma reserva com status " + reserva.getStatus());
        }
    }

    // --------------------------------------------------------------- consumir

    @Transactional
    public ReservaResponse consumir(UUID id, ConsumirReservaRequest request) {
        ReservaEstoque reserva = buscarComLock(id);
        if ((reserva.getStatus() == StatusReserva.PENDENTE || reserva.getStatus() == StatusReserva.CONFIRMADA) && !reserva.getExpiraEm().isAfter(LocalDateTime.now())) throw new ConflitoException("Reserva expirada");
        switch (reserva.getStatus()) {
            case CONSUMIDA:
                // Idempotência: repetir o consumo NÃO gera uma segunda baixa
                return resposta(reserva, "Reserva já consumida; nenhuma baixa adicional foi realizada");
            case CONFIRMADA:
                UUID responsavel = (request != null && request.responsavelId() != null)
                        ? request.responsavelId()
                        : reserva.getSolicitanteId();
                for (ItemReserva item : reserva.getItens()) {
                    for (AlocacaoReservaLote alocacao : item.getAlocacoes()) {
                        estoqueGateway.baixarBloqueado(alocacao.getLoteEstoqueId(),
                                alocacao.getQuantidadeAlocada(), reserva.getId(), responsavel);
                    }
                }
                reserva.setStatus(StatusReserva.CONSUMIDA);
                reservaRepository.save(reserva);
                return resposta(reserva, "Materiais consumidos com sucesso");
            case PENDENTE:
                throw new ConflitoException("A reserva precisa ser confirmada antes de ser consumida");
            default:
                throw new ConflitoException("Não é possível consumir uma reserva com status " + reserva.getStatus());
        }
    }

    // ---------------------------------------------------------------- expirar

    /** Chamado pela rotina agendada. Cada reserva vencida é expirada em sua própria transação. */
    @Transactional
    public void expirar(UUID id) {
        ReservaEstoque reserva = reservaRepository.findByIdParaAtualizacao(id).orElse(null);
        if (reserva == null) {
            return;
        }
        boolean ativa = reserva.getStatus() == StatusReserva.PENDENTE
                || reserva.getStatus() == StatusReserva.CONFIRMADA;
        if (ativa && reserva.getExpiraEm().isBefore(LocalDateTime.now())) {
            liberarAlocacoes(reserva);
            reserva.setStatus(StatusReserva.EXPIRADA);
            reservaRepository.save(reserva);
            log.info("Reserva {} expirada e materiais liberados", id);
        }
    }

    // -------------------------------------------------------------- auxiliares

    private void marcarConfirmada(ReservaEstoque reserva) {
        reserva.setStatus(StatusReserva.CONFIRMADA);
        reserva.setExpiraEm(LocalDateTime.now().plusHours(properties.getConfirmadaHoras()));
    }

    private void liberarAlocacoes(ReservaEstoque reserva) {
        for (ItemReserva item : reserva.getItens()) {
            for (AlocacaoReservaLote alocacao : item.getAlocacoes()) {
                estoqueGateway.liberarBloqueio(alocacao.getLoteEstoqueId(), alocacao.getQuantidadeAlocada());
            }
        }
    }

    /** Desfaz bloqueios já feitos quando algo falha no meio da criação (garante "tudo ou nada"). */
    private void compensar(List<AlocacaoLote> bloqueios) {
        for (AlocacaoLote b : bloqueios) {
            try {
                estoqueGateway.liberarBloqueio(b.loteEstoqueId(), b.quantidade());
            } catch (RuntimeException e) {
                log.error("Falha ao liberar bloqueio do lote {} durante compensação", b.loteEstoqueId(), e);
            }
        }
    }

    private ReservaEstoque buscarComLock(UUID id) {
        return reservaRepository.findByIdParaAtualizacao(id).orElseThrow(() -> naoEncontrada(id));
    }

    private RecursoNaoEncontradoException naoEncontrada(UUID id) {
        return new RecursoNaoEncontradoException("Reserva não encontrada: " + id);
    }

    private ReservaResponse resposta(ReservaEstoque reserva, String mensagem) {
        return new ReservaResponse(reserva.getId(), reserva.getStatus(), mensagem);
    }
}

package br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Material (produto) solicitado em uma reserva. */
@Entity
@Table(name = "item_reserva")
@Getter
@Setter
public class ItemReserva {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false)
    private ReservaEstoque reserva;

    @Column(name = "produto_id", nullable = false)
    private UUID produtoId;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal quantidade;

    @OneToMany(mappedBy = "itemReserva", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AlocacaoReservaLote> alocacoes = new ArrayList<>();

    public void adicionarAlocacao(AlocacaoReservaLote alocacao) {
        alocacao.setItemReserva(this);
        this.alocacoes.add(alocacao);
    }
}

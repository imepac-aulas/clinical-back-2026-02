package br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** Relaciona um produto (módulo 1) ao kit e informa a quantidade necessária. */
@Entity
@Table(name = "item_kit",
        uniqueConstraints = @UniqueConstraint(name = "uk_item_kit_kit_produto",
                columnNames = {"kit_procedimento_id", "produto_id"}))
@Getter
@Setter
public class ItemKit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kit_procedimento_id", nullable = false)
    private KitProcedimento kitProcedimento;

    /** ID do produto (pertence ao módulo da Pessoa 1). */
    @Column(name = "produto_id", nullable = false)
    private UUID produtoId;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal quantidade;
}

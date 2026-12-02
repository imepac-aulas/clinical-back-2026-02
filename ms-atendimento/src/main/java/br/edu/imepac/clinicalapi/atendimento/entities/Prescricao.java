package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "prescricao")
@Getter
@Setter
public class Prescricao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atendimento_id", nullable = false)
    private Atendimento atendimento;

    @Column(name = "emitida_em", nullable = false)
    private LocalDateTime emitidaEm;

    @Column(columnDefinition = "TEXT")
    private String orientacoes;

    @OneToMany(mappedBy = "prescricao", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPrescricao> itens = new ArrayList<>();

    public void adicionarItem(ItemPrescricao item) {
        item.setPrescricao(this);
        itens.add(item);
    }

    @PrePersist
    public void antesDeSalvar() {
        if (emitidaEm == null) {
            emitidaEm = LocalDateTime.now();
        }
    }
}

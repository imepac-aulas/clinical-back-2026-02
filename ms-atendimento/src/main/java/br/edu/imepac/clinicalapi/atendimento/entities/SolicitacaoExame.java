package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "solicitacao_exame")
@Getter
@Setter
public class SolicitacaoExame {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atendimento_id", nullable = false)
    private Atendimento atendimento;

    /** Diagnóstico que originou a solicitação (opcional). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "diagnostico_id")
    private Diagnostico diagnostico;

    @Column(name = "solicitada_em", nullable = false)
    private LocalDateTime solicitadaEm;

    @Column(name = "indicacao_clinica", columnDefinition = "TEXT")
    private String indicacaoClinica;

    @OneToMany(mappedBy = "solicitacaoExame", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemSolicitacaoExame> itens = new ArrayList<>();

    public void adicionarItem(ItemSolicitacaoExame item) {
        item.setSolicitacaoExame(this);
        itens.add(item);
    }

    @PrePersist
    public void antesDeSalvar() {
        if (solicitadaEm == null) {
            solicitadaEm = LocalDateTime.now();
        }
    }
}

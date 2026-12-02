package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "item_solicitacao_exame")
@Getter
@Setter
public class ItemSolicitacaoExame {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitacao_exame_id", nullable = false)
    private SolicitacaoExame solicitacaoExame;

    @Column(name = "procedimento_id", nullable = false)
    private Long procedimentoId;

    @Column(name = "descricao_exame")
    private String descricaoExame;
}

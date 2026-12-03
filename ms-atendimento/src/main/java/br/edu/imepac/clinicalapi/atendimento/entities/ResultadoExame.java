package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusResultadoExame;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "resultado_exame")
@Getter
@Setter
public class ResultadoExame {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atendimento_id", nullable = false)
    private Atendimento atendimento;

    @Column(name = "responsavel_id", nullable = false)
    private Long responsavelId;

    @Column(name = "publicado_em")
    private LocalDateTime publicadoEm;

    @Column(columnDefinition = "TEXT")
    private String laudo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusResultadoExame status;

    @OneToMany(mappedBy = "resultadoExame", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AnexoClinico> anexos = new ArrayList<>();

    public void adicionarAnexo(AnexoClinico anexo) {
        anexo.setResultadoExame(this);
        anexos.add(anexo);
    }

    @PrePersist
    public void antesDeSalvar() {
        if (status == null) {
            status = StatusResultadoExame.PENDENTE;
        }
    }
}

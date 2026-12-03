package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "anexo_clinico")
@Getter
@Setter
public class AnexoClinico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resultado_exame_id", nullable = false)
    private ResultadoExame resultadoExame;

    @Column(name = "nome_arquivo", nullable = false)
    private String nomeArquivo;

    @Column(name = "referencia_arquivo", nullable = false, length = 500)
    private String referenciaArquivo;

    @Column(name = "tipo_conteudo", length = 100)
    private String tipoConteudo;
}

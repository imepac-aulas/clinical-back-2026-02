package br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Modelo de materiais para determinado procedimento (ex.: Coleta de sangue, Curativo, Sutura). */
@Entity
@Table(name = "kit_procedimento")
@Getter
@Setter
public class KitProcedimento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(length = 500)
    private String descricao;

    @Column(nullable = false)
    private Boolean ativo = true;
}

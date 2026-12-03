package br.edu.imepac.clinicalapi.estoque.estoque;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "tb_lote_estoque")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LoteEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID produtoId; // ID que virá integrado do Módulo 1 do seu grupo

    private String codigoLote;
    private LocalDate dataValidade;
    private Integer saldo;
    private Integer quantidadeReservada = 0;

    @ManyToOne
    @JoinColumn(name = "local_estoque_id")
    private LocalEstoque localEstoque;
}

package br.edu.imepac.clinicalapi.estoque.estoque;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Table(name = "tb_item_recebimento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ItemRecebimento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "recebimento_compra_id")
    private RecebimentoCompra recebimentoCompra;

    private UUID produtoId; // ID do produto que vem do Módulo 1
    private Integer quantidadeRecebida;
}

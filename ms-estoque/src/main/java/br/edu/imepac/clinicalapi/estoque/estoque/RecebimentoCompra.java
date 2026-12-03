package br.edu.imepac.clinicalapi.estoque.estoque;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;

@Entity
@Table(name = "tb_recebimento_compra")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RecebimentoCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID compraId; // ID da compra que vem integrado do Módulo 1
    private LocalDateTime dataRecebimento = LocalDateTime.now();
    private String observacao;

    @OneToMany(mappedBy = "recebimentoCompra", cascade = CascadeType.ALL)
    private List<ItemRecebimento> itens;
}

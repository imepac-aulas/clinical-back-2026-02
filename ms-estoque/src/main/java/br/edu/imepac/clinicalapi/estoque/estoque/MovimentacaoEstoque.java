package br.edu.imepac.clinicalapi.estoque.estoque;


import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tb_movimentacao_estoque")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MovimentacaoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "lote_estoque_id")
    private LoteEstoque loteEstoque;

    private String tipoMovimentacao; // ENTRADA ou SAIDA
    private String origemMovimentacao; // COMPRA, TRANSFERENCIA, etc.
    private Integer quantidade;
    private LocalDateTime dataHoraMovimentacao = LocalDateTime.now();
    private String justificativa;
}

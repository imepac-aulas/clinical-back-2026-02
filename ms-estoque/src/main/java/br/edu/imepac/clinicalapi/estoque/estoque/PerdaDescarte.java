package br.edu.imepac.clinicalapi.estoque.estoque;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tb_perda_descarte")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PerdaDescarte {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "lote_estoque_id")
    private LoteEstoque loteEstoque;

    private String tipoPerdaDescarte; // VENCIMENTO, AVARIA, CONTAMINACAO
    private Integer quantidade;
    private LocalDateTime dataHoraRegistro = LocalDateTime.now();
    private String justificativa;
}

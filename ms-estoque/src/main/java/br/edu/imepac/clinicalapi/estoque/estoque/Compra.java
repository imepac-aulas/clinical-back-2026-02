package br.edu.imepac.clinicalapi.estoque.estoque;
import jakarta.persistence.*; import lombok.*; import java.util.UUID;
@Entity @Getter @Setter @NoArgsConstructor @Table(name="tb_compra") public class Compra { @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id; @jakarta.validation.constraints.NotNull private UUID fornecedorId; private String status="ABERTA"; @jakarta.validation.constraints.NotNull private java.time.LocalDate data=java.time.LocalDate.now(); }

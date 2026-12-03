package br.edu.imepac.clinicalapi.estoque.estoque;
import jakarta.persistence.*; import lombok.*; import java.util.UUID;
@Entity @Getter @Setter @NoArgsConstructor @Table(name="tb_unidademedida") public class UnidadeMedida { @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id; @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=255) private String nome; @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=255) private String sigla; }

package br.edu.imepac.clinicalapi.estoque.estoque;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.util.UUID;
@Entity @Table(name="tb_unidade") @Getter @Setter @NoArgsConstructor
public class Unidade {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @NotBlank @Size(max=255) private String nome;
 @Size(max=255) private String endereco;
}

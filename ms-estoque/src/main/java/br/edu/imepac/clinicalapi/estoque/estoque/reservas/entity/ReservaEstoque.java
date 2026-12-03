package br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.enums.StatusReserva;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Reserva de materiais vinculada a um agendamento. Reservar NÃO reduz o saldo físico. */
@Entity
@Table(name = "reserva_estoque")
@Getter
@Setter
public class ReservaEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "agendamento_id", nullable = false)
    private UUID agendamentoId;

    @Column(name = "solicitante_id", nullable = false)
    private UUID solicitanteId;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    @Enumerated(EnumType.STRING)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatusReserva status;

    @OneToMany(mappedBy = "reserva", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemReserva> itens = new ArrayList<>();

    public void adicionarItem(ItemReserva item) {
        item.setReserva(this);
        this.itens.add(item);
    }
}

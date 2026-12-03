package br.edu.imepac.clinicalapi.agendamento.entities;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "agenda_medico")
public class AgendaMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // um médico só pode ter uma agenda (unique). os horários de atendimento do médico ficam no
    // ms-administrativo (GET /disponibilidades/agenda); aqui ficam só o liga/desliga e os bloqueios
    @Column(nullable = false, unique = true)
    private Long medicoId;

    @Column(nullable = false)
    private Boolean ativo = true;

    @OneToMany(mappedBy = "agenda", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BloqueioAgenda> bloqueios = new ArrayList<>();

    public AgendaMedico() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMedicoId() {
        return medicoId;
    }

    public void setMedicoId(Long medicoId) {
        this.medicoId = medicoId;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public List<BloqueioAgenda> getBloqueios() {
        return bloqueios;
    }

    public void setBloqueios(List<BloqueioAgenda> bloqueios) {
        this.bloqueios = bloqueios;
    }

    public void adicionarBloqueio(BloqueioAgenda bloqueio) {
        bloqueios.add(bloqueio);
        bloqueio.setAgenda(this);
    }

}

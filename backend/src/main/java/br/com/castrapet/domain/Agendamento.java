package br.com.castrapet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "agendamentos")
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pet_id", nullable = false, updatable = false)
    private Pet pet;

    @Column(nullable = false)
    private LocalDate dataAgendamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAgendamento status = StatusAgendamento.AGENDADO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "veterinario_id")
    private Usuario veterinario;

    /** Controle otimista de concorrência (dois veterinários não iniciam o mesmo atendimento). */
    @Version
    @Column(name = "versao", nullable = false)
    private long versao;

    @Column(nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    @Column(nullable = false)
    private Instant atualizadoEm = Instant.now();

    protected Agendamento() {
    }

    public Agendamento(Pet pet, LocalDate dataAgendamento) {
        this.pet = pet;
        this.dataAgendamento = dataAgendamento;
    }

    public Long getId() {
        return id;
    }

    public Pet getPet() {
        return pet;
    }

    public LocalDate getDataAgendamento() {
        return dataAgendamento;
    }

    public StatusAgendamento getStatus() {
        return status;
    }

    public Usuario getVeterinario() {
        return veterinario;
    }

    public void cancelar() {
        mudarStatus(StatusAgendamento.CANCELADO);
    }

    public void iniciar(Usuario veterinario) {
        this.veterinario = veterinario;
        mudarStatus(StatusAgendamento.EM_ATENDIMENTO);
    }

    public void finalizar(boolean aptoParaCirurgia) {
        mudarStatus(aptoParaCirurgia ? StatusAgendamento.CONCLUIDO : StatusAgendamento.NAO_APTO);
    }

    private void mudarStatus(StatusAgendamento novo) {
        this.status = novo;
        this.atualizadoEm = Instant.now();
    }
}

package br.com.castrapet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "atendimentos")
public class Atendimento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agendamento_id", nullable = false, updatable = false)
    private Agendamento agendamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "veterinario_id", nullable = false, updatable = false)
    private Usuario veterinario;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal pesoKg;

    @Column(nullable = false)
    private boolean aptoParaCirurgia;

    @Column(length = 200)
    private String anestesia;

    @Column(length = 500)
    private String medicacao;

    @Column(length = 1000)
    private String intercorrencias;

    @Column(length = 1000)
    private String orientacoesPosOperatorio;

    @Column(length = 1000)
    private String observacoes;

    @Column(nullable = false, updatable = false)
    private Instant realizadoEm = Instant.now();

    protected Atendimento() {
    }

    public Atendimento(Agendamento agendamento, Usuario veterinario, BigDecimal pesoKg, boolean aptoParaCirurgia,
                       String anestesia, String medicacao, String intercorrencias,
                       String orientacoesPosOperatorio, String observacoes) {
        this.agendamento = agendamento;
        this.veterinario = veterinario;
        this.pesoKg = pesoKg;
        this.aptoParaCirurgia = aptoParaCirurgia;
        this.anestesia = anestesia;
        this.medicacao = medicacao;
        this.intercorrencias = intercorrencias;
        this.orientacoesPosOperatorio = orientacoesPosOperatorio;
        this.observacoes = observacoes;
    }

    public Long getId() {
        return id;
    }

    public Agendamento getAgendamento() {
        return agendamento;
    }

    public Usuario getVeterinario() {
        return veterinario;
    }

    public BigDecimal getPesoKg() {
        return pesoKg;
    }

    public boolean isAptoParaCirurgia() {
        return aptoParaCirurgia;
    }

    public String getAnestesia() {
        return anestesia;
    }

    public String getMedicacao() {
        return medicacao;
    }

    public String getIntercorrencias() {
        return intercorrencias;
    }

    public String getOrientacoesPosOperatorio() {
        return orientacoesPosOperatorio;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public Instant getRealizadoEm() {
        return realizadoEm;
    }
}

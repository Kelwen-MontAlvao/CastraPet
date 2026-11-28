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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "pets")
public class Pet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tutor_id", nullable = false, updatable = false)
    private Usuario tutor;

    @Column(nullable = false, length = 80)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Especie especie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Porte porte;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Sexo sexo;

    @Column(nullable = false, length = 40)
    private String idade;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal pesoKg;

    @Column(nullable = false)
    private boolean vacinacaoEmDia;

    @Column(length = 500)
    private String observacoes;

    @Column(nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected Pet() {
    }

    public Pet(Usuario tutor, String nome, Especie especie, Porte porte, Sexo sexo, String idade,
               BigDecimal pesoKg, boolean vacinacaoEmDia, String observacoes) {
        this.tutor = tutor;
        this.nome = nome;
        this.especie = especie;
        this.porte = porte;
        this.sexo = sexo;
        this.idade = idade;
        this.pesoKg = pesoKg;
        this.vacinacaoEmDia = vacinacaoEmDia;
        this.observacoes = observacoes;
    }

    public Long getId() {
        return id;
    }

    public Usuario getTutor() {
        return tutor;
    }

    public String getNome() {
        return nome;
    }

    public Especie getEspecie() {
        return especie;
    }

    public Porte getPorte() {
        return porte;
    }

    public Sexo getSexo() {
        return sexo;
    }

    public String getIdade() {
        return idade;
    }

    public BigDecimal getPesoKg() {
        return pesoKg;
    }

    public boolean isVacinacaoEmDia() {
        return vacinacaoEmDia;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setPesoKg(BigDecimal pesoKg) {
        this.pesoKg = pesoKg;
    }

    /** Atualiza os dados cadastrais quando o tutor reagenda o mesmo pet. */
    public void atualizar(Porte porte, Sexo sexo, String idade, BigDecimal pesoKg,
                          boolean vacinacaoEmDia, String observacoes) {
        this.porte = porte;
        this.sexo = sexo;
        this.idade = idade;
        this.pesoKg = pesoKg;
        this.vacinacaoEmDia = vacinacaoEmDia;
        this.observacoes = observacoes;
    }
}

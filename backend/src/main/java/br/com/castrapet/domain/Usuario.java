package br.com.castrapet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    /** Cifrado (AES-256-GCM) pela aplicação. */
    @Column(length = 120)
    private String cpf;

    /** HMAC-SHA256 do CPF, usado apenas para garantir unicidade. */
    @Column(length = 64)
    private String cpfHash;

    /** Cifrado (AES-256-GCM) pela aplicação. */
    @Column(length = 120)
    private String telefone;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Perfil perfil;

    @Column(length = 20)
    private String crmv;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected Usuario() {
    }

    public Usuario(String nome, String cpf, String cpfHash, String telefone, String email, String senhaHash,
                   Perfil perfil, String crmv) {
        this.nome = nome;
        this.cpf = cpf;
        this.cpfHash = cpfHash;
        this.telefone = telefone;
        this.email = email;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
        this.crmv = crmv;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public String getCrmv() {
        return crmv;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}

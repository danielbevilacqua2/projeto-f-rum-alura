package br.com.bevilacqua.hotelalura.domain.hospede;

import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "hospedes")
public class Hospede {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, length = 100)
    private String sobrenome;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Column(nullable = false, length = 80)
    private String nacionalidade;

    @Column(nullable = false, length = 30)
    private String telefone;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    protected Hospede() {
    }

    public Hospede(String nome, String sobrenome, LocalDate dataNascimento, String nacionalidade, String telefone, Usuario usuario) {
        this.nome = nome.trim();
        this.sobrenome = sobrenome.trim();
        this.dataNascimento = dataNascimento;
        this.nacionalidade = nacionalidade.trim();
        this.telefone = telefone.trim();
        this.usuario = usuario;
        this.dataCriacao = LocalDateTime.now();
    }

    @PrePersist
    void prePersist() {
        if (this.dataCriacao == null) {
            this.dataCriacao = LocalDateTime.now();
        }
    }

    public void atualizar(String nome, String sobrenome, LocalDate dataNascimento, String nacionalidade, String telefone) {
        this.nome = nome.trim();
        this.sobrenome = sobrenome.trim();
        this.dataNascimento = dataNascimento;
        this.nacionalidade = nacionalidade.trim();
        this.telefone = telefone.trim();
    }

    public String getNomeCompleto() {
        return nome + " " + sobrenome;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getSobrenome() {
        return sobrenome;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public String getNacionalidade() {
        return nacionalidade;
    }

    public String getTelefone() {
        return telefone;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }
}

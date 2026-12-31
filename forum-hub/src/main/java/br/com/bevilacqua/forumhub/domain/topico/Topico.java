package br.com.bevilacqua.forumhub.domain.topico;

import br.com.bevilacqua.forumhub.domain.resposta.Resposta;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "topicos")
public class Topico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensagem;

    @Column(nullable = false, length = 120)
    private String curso;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusTopico status;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    @OneToMany(mappedBy = "topico", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<Resposta> respostas = new ArrayList<>();

    protected Topico() {
    }

    public Topico(String titulo, String mensagem, String curso, Usuario autor) {
        this.titulo = titulo.trim();
        this.mensagem = mensagem.trim();
        this.curso = curso.trim();
        this.status = StatusTopico.ABERTO;
        this.dataCriacao = LocalDateTime.now();
        this.autor = Objects.requireNonNull(autor, "Autor é obrigatório");
    }

    @PrePersist
    void prePersist() {
        if (this.dataCriacao == null) {
            this.dataCriacao = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = StatusTopico.ABERTO;
        }
    }

    public void atualizar(String titulo, String mensagem, String curso, StatusTopico status) {
        if (titulo != null && !titulo.isBlank()) {
            this.titulo = titulo.trim();
        }
        if (mensagem != null && !mensagem.isBlank()) {
            this.mensagem = mensagem.trim();
        }
        if (curso != null && !curso.isBlank()) {
            this.curso = curso.trim();
        }
        if (status != null) {
            this.status = status;
        }
    }

    public void marcarComoRespondido() {
        this.status = StatusTopico.RESPONDIDO;
    }

    public boolean estaFechado() {
        return this.status == StatusTopico.FECHADO;
    }

    public boolean pertenceA(Usuario usuario) {
        return usuario != null && this.autor != null && Objects.equals(this.autor.getId(), usuario.getId());
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public String getCurso() {
        return curso;
    }

    public StatusTopico getStatus() {
        return status;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    public Usuario getAutor() {
        return autor;
    }

    public List<Resposta> getRespostas() {
        return respostas;
    }
}

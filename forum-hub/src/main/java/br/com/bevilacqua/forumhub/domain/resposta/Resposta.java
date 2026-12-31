package br.com.bevilacqua.forumhub.domain.resposta;

import br.com.bevilacqua.forumhub.domain.topico.Topico;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "respostas")
public class Resposta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensagem;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @Column(nullable = false)
    private boolean solucao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topico_id", nullable = false)
    private Topico topico;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    protected Resposta() {
    }

    public Resposta(String mensagem, Topico topico, Usuario autor) {
        this.mensagem = mensagem.trim();
        this.topico = Objects.requireNonNull(topico, "Tópico é obrigatório");
        this.autor = Objects.requireNonNull(autor, "Autor é obrigatório");
        this.solucao = false;
        this.dataCriacao = LocalDateTime.now();
    }

    @PrePersist
    void prePersist() {
        if (this.dataCriacao == null) {
            this.dataCriacao = LocalDateTime.now();
        }
    }

    public void atualizarMensagem(String novaMensagem) {
        this.mensagem = novaMensagem.trim();
    }

    public void marcarComoSolucao() {
        this.solucao = true;
    }

    public boolean pertenceA(Usuario usuario) {
        return usuario != null && this.autor != null && Objects.equals(this.autor.getId(), usuario.getId());
    }

    public Long getId() {
        return id;
    }

    public String getMensagem() {
        return mensagem;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    public boolean isSolucao() {
        return solucao;
    }

    public Topico getTopico() {
        return topico;
    }

    public Usuario getAutor() {
        return autor;
    }
}

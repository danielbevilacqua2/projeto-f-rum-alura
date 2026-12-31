package br.com.bevilacqua.hotelalura.domain.reserva;

import br.com.bevilacqua.hotelalura.domain.hospede.Hospede;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "reservas")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_reserva", nullable = false, unique = true, length = 20)
    private String numeroReserva;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hospede_id", nullable = false)
    private Hospede hospede;

    @Column(name = "data_entrada", nullable = false)
    private LocalDate dataEntrada;

    @Column(name = "data_saida", nullable = false)
    private LocalDate dataSaida;

    @Column(name = "valor_diaria", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorDiaria;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pagamento", nullable = false, length = 30)
    private FormaPagamento formaPagamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    protected Reserva() {
    }

    public Reserva(
            String numeroReserva,
            Hospede hospede,
            LocalDate dataEntrada,
            LocalDate dataSaida,
            BigDecimal valorDiaria,
            BigDecimal valorTotal,
            FormaPagamento formaPagamento,
            Usuario usuario
    ) {
        this.numeroReserva = numeroReserva;
        this.hospede = hospede;
        this.dataEntrada = dataEntrada;
        this.dataSaida = dataSaida;
        this.valorDiaria = valorDiaria;
        this.valorTotal = valorTotal;
        this.formaPagamento = formaPagamento;
        this.usuario = usuario;
        this.dataCriacao = LocalDateTime.now();
    }

    @PrePersist
    void prePersist() {
        if (this.dataCriacao == null) {
            this.dataCriacao = LocalDateTime.now();
        }
    }

    public void atualizar(
            Hospede hospede,
            LocalDate dataEntrada,
            LocalDate dataSaida,
            BigDecimal valorDiaria,
            BigDecimal valorTotal,
            FormaPagamento formaPagamento
    ) {
        this.hospede = hospede;
        this.dataEntrada = dataEntrada;
        this.dataSaida = dataSaida;
        this.valorDiaria = valorDiaria;
        this.valorTotal = valorTotal;
        this.formaPagamento = formaPagamento;
    }

    public long getQuantidadeDiarias() {
        return ChronoUnit.DAYS.between(dataEntrada, dataSaida);
    }

    public Long getId() {
        return id;
    }

    public String getNumeroReserva() {
        return numeroReserva;
    }

    public Hospede getHospede() {
        return hospede;
    }

    public LocalDate getDataEntrada() {
        return dataEntrada;
    }

    public LocalDate getDataSaida() {
        return dataSaida;
    }

    public BigDecimal getValorDiaria() {
        return valorDiaria;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }
}

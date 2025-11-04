package com.pece.agencia.api.domain;

import com.pece.agencia.api.domain.hibernate.UuidV7BasedID;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "PACOTE")
@Data
public class Pacote {
    @Id
    @UuidV7BasedID
    @JdbcTypeCode(Types.VARCHAR)
    @Column(name = "ID")
    private UUID id;

    @Column(name = "DESCRICAO")
    private String descricao;

    @ManyToOne
    @JoinColumn(name = "DESTINO_ID")
    private Localidade destino;

    @Column(name = "DISPONIBILIDADE")
    private int disponibilidade;

    @Column(name = "PERCENTUAL_DESCONTO")
    private double percentualDesconto;

    @OneToMany
    @JoinColumn(name = "PACOTE_ID")
    private List<Oferta> ofertas;

    @Column(name="DURACAO_VIAGEM")
    private int duracaoViagem;

    @Enumerated(EnumType.STRING)
    @Column(name = "TIPO_DESCONTO")
    private TipoDesconto tipoDesconto;

    @ManyToOne
    @JoinColumn(name = "VALIDADE_ID")
    private Periodo validade;

    public double getValorDescontoPromocional() {
        return getValorDescontoPromocional(LocalDate.now());
    }

    public double getValorDescontoPromocional(LocalDate dataCompra) {
        if (this.tipoDesconto == TipoDesconto.FIXO) {
            return getPrecoBase() * percentualDesconto;
        } else if (this.tipoDesconto == TipoDesconto.POR_ANTECIPACAO) {
            long diasAntecedencia = java.time.temporal.ChronoUnit.DAYS.between(dataCompra, this.validade.getInicio());
            double descontoAjustado = Math.max((diasAntecedencia / 30.0) * percentualDesconto, percentualDesconto);
            return Math.max(0, descontoAjustado * percentualDesconto);
        } else {
            throw new IllegalArgumentException("Tipo de desconto desconhecido " + this.tipoDesconto);
        }
    }

    public <T extends Oferta> T ofertaDoTipo(Class<T> clazz) {
        return (T) ofertas.stream()
                        .filter(item -> clazz.isInstance(item))
                        .findFirst()
                        .orElse(null);
    }
    public double getValorTotalAPagar() {
        return getPrecoBase() - getValorDescontoPromocional();
    }

    public double getPrecoBase() {
        return ofertas.stream().mapToDouble(Oferta::getPreco).sum();
    }
}

package com.pece.agencia.api.controller.v1;

import com.pece.agencia.api.controller.v1.dto.*;
import com.pece.agencia.api.controller.v1.dto.Cliente;
import com.pece.agencia.api.controller.v1.dto.Endereco;
import com.pece.agencia.api.controller.v1.dto.Localidade;
import com.pece.agencia.api.controller.v1.dto.Pacote;
import com.pece.agencia.api.domain.*;

import java.time.format.DateTimeFormatter;

public class Builder {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static Localidade build(com.pece.agencia.api.domain.Localidade localidade) {
        Localidade dto = new Localidade();

        dto.setId(localidade.getId());
        dto.setEstado(Localidade.EstadoEnum.valueOf(localidade.getEstado().name()));
        dto.setCodigoLocadoraVeiculo(localidade.getCodigoPlataformaLocacaoVeiculo());
        dto.setNomeCidade(localidade.getNomeCidade());

        return dto;
    }

    public static PacoteItemsInner build(OfertaLocacaoVeiculo oferta) {
        AluguelCarro dto = new AluguelCarro();

        dto.setId(oferta.getId());
        dto.setPreco(oferta.getPreco());

        dto.setCategoriaCarro(oferta.getCategoriaVeiculo());
        dto.setNomeLocadora(oferta.getParceiroResponsavel().getNome());
        dto.setEmail(oferta.getParceiroResponsavel().getEmailContato());
        dto.setTelefone(oferta.getParceiroResponsavel().getTelefoneContato());

        return dto;
    }

    public static PacoteItemsInner build(OfertaTransladoAereo oferta) {
        TransladoAereoItem dto = new TransladoAereoItem();

        dto.setId(oferta.getId());
        dto.setPreco(oferta.getPreco());

        dto.setNomeCompanhia(oferta.getParceiroResponsavel().getNome());
        dto.setVooIdaNumero(oferta.getVooIda().getNumero());
        dto.setVooVoltaNumero(oferta.getVooVolta().getNumero());
        dto.setVooIdaHora(oferta.getVooIda().getHorario().format(TIME_FORMAT));
        dto.setVooVoltaHora(oferta.getVooVolta().getHorario().format(TIME_FORMAT));
        dto.setEmail(oferta.getParceiroResponsavel().getEmailContato());
        dto.setTelefone(oferta.getParceiroResponsavel().getTelefoneContato());

        return dto;
    }

    public static PacoteItemsInner build(OfertaHospedagem oferta) {
        ReservaHotel dto = new ReservaHotel();

        dto.setId(oferta.getId());
        dto.setPreco(oferta.getPreco());

        dto.setNomeHotel(oferta.getParceiroResponsavel().getNome());
        dto.setEndereco(Builder.build(oferta.getParceiroResponsavel().getEndereco()));
        dto.setIdPlataforma(oferta.getParceiroResponsavel().getIdPlataforma());
        dto.setEmail(oferta.getParceiroResponsavel().getEmailContato());
        dto.setTelefone(oferta.getParceiroResponsavel().getTelefoneContato());

        return dto;
    }

    public static PacoteItemsInner build(Oferta<?> oferta) {
        return switch (oferta) {
            case OfertaLocacaoVeiculo lv -> Builder.build(lv);
            case OfertaTransladoAereo ta -> Builder.build(ta);
            case OfertaHospedagem h -> Builder.build(h);
            default -> throw new IllegalStateException("Unexpected value: " + oferta);
        };
    }

    public static Pacote build(com.pece.agencia.api.domain.Pacote pacote) {
        Pacote dto = new Pacote();

        dto.setId(pacote.getId());
        dto.setNome(pacote.getDescricao());
        dto.setLocalidade(Builder.build(pacote.getDestino()));
        dto.setDataInicio(pacote.getValidade().getInicio());
        dto.setDataFim(pacote.getValidade().getFim());
        dto.setDisponibilidade(pacote.getDisponibilidade());
        dto.setDesconto(pacote.getPercentualDesconto());
        dto.setItems(pacote.getOfertas().stream().map(Builder::build).toList());
        dto.setDuracao(pacote.getDuracaoViagem());
        dto.setTipoDesconto(pacote.getTipoDesconto() == TipoDesconto.POR_ANTECIPACAO
                ? Pacote.TipoDescontoEnum.COMPRA_ANTECIPADA : Pacote.TipoDescontoEnum.valueOf(pacote.getTipoDesconto().name()));
        dto.setValorDesconto(pacote.getValorDescontoPromocional());
        dto.setPreco(pacote.getPrecoBase());
        dto.setCusto(pacote.getValorTotalAPagar());

        return dto;
    }

    public static Compra build(Contratacao contratacao) {
        Compra dto = new Compra();

        dto.setId(contratacao.getId());
        dto.setCliente(Builder.build(contratacao.getCliente()));
        dto.setPacote(Builder.build(contratacao.getPacoteContratado()));
        dto.setDataIda(contratacao.getPeriodoViagem().getInicio());
        dto.setDataVolta(contratacao.getPeriodoViagem().getFim());
        dto.setDataCompra(contratacao.getMomentoCompra());
        dto.setValorTotal(contratacao.getValorTotal());
        dto.setDesconto(contratacao.getValorDesconto());
        dto.setValorPago(contratacao.getValorPago());
        dto.setStripeChargeId(contratacao.getStripeChargeId());
        dto.setReservaHotel(contratacao.getReservaHotel());
        dto.setReservaVooIda(contratacao.getReservaVooIda().getETicket());
        dto.setAssentoVooIda(contratacao.getReservaVooIda().getAssento());
        dto.setEmbarqueVooIda(contratacao.getReservaVooIda().getHorarioEmbarque());
        dto.setReservaVooVolta(contratacao.getReservaVooVolta().getETicket());
        dto.setAssentoVooVolta(contratacao.getReservaVooVolta().getAssento());
        dto.setEmbarqueVooVolta(contratacao.getReservaVooVolta().getHorarioEmbarque());
        dto.setReservaVeiculo(contratacao.getLocalizadorReservaVeiculo());

        return dto;
    }

    public static Endereco build(com.pece.agencia.api.domain.Endereco endereco) {
        Endereco dto = new Endereco();

        dto.setId(endereco.getId());
        dto.setCep(endereco.getCep());
        dto.setLocalidade(Builder.build(endereco.getLocalidade()));
        dto.setLogradouro(endereco.getLogradouro());
        dto.setNumero(endereco.getNumero());
        dto.setComplemento(endereco.getComplemento());
        dto.setBairro(endereco.getBairro());

        return dto;
    }

    public static Cliente build(com.pece.agencia.api.domain.Cliente cliente) {
        Cliente dto = new Cliente();

        dto.setId(cliente.getId());
        dto.setNome(cliente.getNome());
        dto.setDataNascimento(cliente.getDataNascimento());
        dto.setEmail(cliente.getEmail());
        dto.setTelefone(cliente.getTelefone());
        dto.setEndereco(Builder.build(cliente.getEndereco()));

        return dto;
    }


}

package com.pece.agencia.api.service;

import com.pece.agencia.api.domain.*;
import com.pece.agencia.api.repository.ContratacaoRepository;
import com.pece.agencia.api.repository.DadosVooRepository;
import com.pece.agencia.api.repository.PeriodoRepository;
import com.pece.agencia.api.repository.ReservaVooRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.Charge;
import com.stripe.model.Token;
import com.stripe.param.ChargeCreateParams;
import com.stripe.param.TokenCreateParams;
import jakarta.validation.constraints.Future;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Validated
public class ContratacaoService {
    private final ContratacaoRepository contratacaoRepository;
    private final PeriodoRepository periodoRepository;
    private final PacoteService pacoteService;
    private final ClienteService clienteService;
    private final ReservaVooRepository reservaVooRepository;
    private final DadosVooRepository dadosVooRepository;

    @Value("${plataforma.hotel.url}")
    private String plataformaHotelBaseUrl;

    @Value("${plataforma.empresa-aerea.url}")
    private String plataformaEmpresaAereaBaseUrl;

    @Value("${plataforma.locadora-veiculos.url}")
    private String plataformaLocadoraVeculosBaseUrl;

    public ContratacaoService(ContratacaoRepository contratacaoRepository, PeriodoRepository periodoRepository, ReservaVooRepository reservaVooRepository, DadosVooRepository dadosVooRepository, PacoteService pacoteService, ClienteService clienteService) {
        this.contratacaoRepository = contratacaoRepository;
        this.periodoRepository = periodoRepository;
        this.pacoteService = pacoteService;
        this.clienteService = clienteService;
        this.reservaVooRepository = reservaVooRepository;
        this.dadosVooRepository = dadosVooRepository;
    }

    public Optional<Contratacao> findById(UUID id) {
        return this.contratacaoRepository.findById(id);
    }

    @Transactional
    public Contratacao contratar(UUID pacoteId, UUID clientId, DadosCartao dadosCartao, @Future LocalDate dataIda) throws Exception {
        Pacote pacote = this.pacoteService.findById(pacoteId).orElseThrow(() -> new Exception("Pacote não encontrado"));

        if (pacote.getDisponibilidade() > 0) {
            pacote.setDisponibilidade(pacote.getDisponibilidade() - 1);
        } else {
            throw new Exception("Não há disponibilidade para o pacote " + pacote.getDescricao());
        }

        Periodo periodoViagem = new Periodo();
        periodoViagem.setInicio(dataIda);
        periodoViagem.setFim(dataIda.plusDays(pacote.getDuracaoViagem()));

        periodoViagem = this.periodoRepository.save(periodoViagem);

        Cliente cliente = this.clienteService.findById(clientId).get();
        Contratacao contratacao = cliente.comprar(pacote, periodoViagem);
        contratacao.setStripeChargeId(this.pagar(dadosCartao, contratacao.getValorPago()));
        contratacao.setReservaHotel(this.reservarHotel(contratacao));
        contratacao.setLocalizadorReservaVeiculo(this.reservarVeiculo(contratacao));

        OfertaTransladoAereo ofertaTransladoAereo = contratacao.getPacoteContratado().ofertaDoTipo(OfertaTransladoAereo.class);

        Map <String, String> vooIda = this.reservarVoo(contratacao.getCliente().getNome(), ofertaTransladoAereo.getVooIda().getNumero(), contratacao.getPeriodoViagem().getInicio());
        Map <String, String> vooVolta = this.reservarVoo(contratacao.getCliente().getNome(), ofertaTransladoAereo.getVooVolta().getNumero(), contratacao.getPeriodoViagem().getFim());

        ReservaVoo reservaVooIda = new ReservaVoo();
        DadosVoo dadosVooIda = new DadosVoo();

        dadosVooIda.setNumero(ofertaTransladoAereo.getVooIda().getNumero());
        dadosVooIda.setHorario(ofertaTransladoAereo.getVooIda().getHorario());
        dadosVooIda = dadosVooRepository.save(dadosVooIda);

        reservaVooIda.setHorarioEmbarque(contratacao.getPeriodoViagem().getInicio().atTime(ofertaTransladoAereo.getVooIda().getHorario()));
        reservaVooIda.setAssento(vooIda.get("assento"));
        reservaVooIda.setETicket(vooIda.get("eticket"));
        reservaVooIda.setDadosVoo(dadosVooIda);

        reservaVooIda = reservaVooRepository.save(reservaVooIda);


        ReservaVoo reservaVooVolta = new ReservaVoo();
        DadosVoo dadosVooVolta = new DadosVoo();

        dadosVooVolta.setNumero(ofertaTransladoAereo.getVooVolta().getNumero());
        dadosVooVolta.setHorario(ofertaTransladoAereo.getVooVolta().getHorario());
        dadosVooVolta = dadosVooRepository.save(dadosVooVolta);

        reservaVooVolta.setHorarioEmbarque(contratacao.getPeriodoViagem().getFim().atTime(ofertaTransladoAereo.getVooVolta().getHorario()));
        reservaVooVolta.setAssento(vooVolta.get("assento"));
        reservaVooVolta.setETicket(vooVolta.get("eticket"));
        reservaVooVolta.setDadosVoo(dadosVooVolta);

        reservaVooVolta = reservaVooRepository.save(reservaVooVolta);


        contratacao.setReservaVooIda(reservaVooIda);
        contratacao.setReservaVooVolta(reservaVooVolta);

        if ((contratacao.getMomentoCompra().isBefore(pacote.getValidade().getInicio())) ||
            (contratacao.getMomentoCompra().isAfter(pacote.getValidade().getFim()))) {
            throw new Exception("Pacote " + pacote.getDescricao() + " fora da validade");
        }

        this.contratacaoRepository.save(contratacao);

        return contratacao;
    }

    private String reservarHotel(Contratacao contratacao) {
        Map<String, String> request = new HashMap<>();
        request.put("hospede", contratacao.getCliente().getNome());
        request.put("data-check-in", contratacao.getPeriodoViagem().getInicio().toString());
        request.put("data-check-out", contratacao.getPeriodoViagem().getFim().toString());

        OfertaHospedagem hospedagem = contratacao.getPacoteContratado().ofertaDoTipo(OfertaHospedagem.class);
        String idPlataforma = ((HotelParceiro)(hospedagem.getParceiroResponsavel())).getIdPlataforma();

        RestTemplate template = new RestTemplate();
        Map<String, String> result = template.postForObject(plataformaHotelBaseUrl + "/api/v1/hoteis/" + idPlataforma + "/reservas", request, Map.class);
        return result.get("numero-reserva");
    }

    private String reservarVeiculo(Contratacao contratacao) {
        Map<String, String> request = new HashMap<>();
        request.put("motorista", contratacao.getCliente().getNome());
        request.put("categoria", contratacao.getPacoteContratado().ofertaDoTipo(OfertaLocacaoVeiculo.class).getCategoriaVeiculo());
        request.put("codigo-cidade", contratacao.getPacoteContratado().getDestino().getCodigoPlataformaLocacaoVeiculo());
        request.put("data-check-in", contratacao.getPeriodoViagem().getInicio().toString());
        request.put("data-check-out", contratacao.getPeriodoViagem().getFim().toString());

        RestTemplate template = new RestTemplate();
        Map<String, String> result = template.postForObject(plataformaLocadoraVeculosBaseUrl + "/api/v1/veiculos/reservas", request, Map.class);
        return result.get("numero-reserva");
    }

    private Map<String, String> reservarVoo(String passageiro, String numeroVoo, LocalDate dataIda) {
        Map<String, String> request = new HashMap<>();
        request.put("passageiro", passageiro);
        request.put("data", dataIda.toString());

        RestTemplate template = new RestTemplate();
        Map<String, String> result = template.postForObject(plataformaEmpresaAereaBaseUrl + "/api/v1/voos/" + numeroVoo + "/reservas", request, Map.class);

        return result;
    }

    private String pagar(DadosCartao dadosCartao, double value) throws StripeException {
        TokenCreateParams.Card card = TokenCreateParams.Card.builder()
                .setNumber(dadosCartao.getNumero())
                .setExpMonth(String.valueOf(dadosCartao.getDataExpiracao().getMonthValue()))
                .setExpYear(String.valueOf(dadosCartao.getDataExpiracao().getYear()))
                .setCvc(dadosCartao.getCvc())
                .build();

        Token token = Token.create(TokenCreateParams.builder().setCard(card).build());

        ChargeCreateParams chargeParams = ChargeCreateParams.builder()
                .setDescription("Venda de Pacote")
                .setCurrency("brl")
                .setAmount((long)(value * 100)) // em centavos
                .setSource(token.getCard().getId())
                .build();
        Charge charge = Charge.create(chargeParams);
        return charge.getId();
    }
}

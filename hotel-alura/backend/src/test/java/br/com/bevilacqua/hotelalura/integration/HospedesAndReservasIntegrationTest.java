package br.com.bevilacqua.hotelalura.integration;

import br.com.bevilacqua.hotelalura.domain.hospede.HospedeRequest;
import br.com.bevilacqua.hotelalura.domain.reserva.FormaPagamento;
import br.com.bevilacqua.hotelalura.domain.reserva.ReservaRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.LoginRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HospedesAndReservasIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String tokenGerente;

    @BeforeEach
    void setUp() throws Exception {
        var result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("gerente@hotelalura.com", "Gerente@2026"))))
                .andExpect(status().isOk())
                .andReturn();
        tokenGerente = objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private long criarHospede(String nome, String sobrenome) throws Exception {
        var req = new HospedeRequest(
                nome,
                sobrenome,
                LocalDate.of(1991, 8, 15),
                "Brasileira",
                "(11) 98765-4321"
        );
        var res = mockMvc.perform(post("/api/hospedes")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    @DisplayName("RF-002 / RF-003 / RF-004: Fluxo completo de hospede, reserva com BigDecimal, busca unificada e bloqueio 409 na exclusao")
    void deveExecutarFluxoCompletoHospedeReservaBuscaEBloqueio409() throws Exception {
        long hospedeComReservaId = criarHospede("Carla", "Mendes");
        long hospedeSemReservaId = criarHospede("Rafael", "Bevilacqua");

        // Busca vazia em hospedes deve listar inclusive quem nao possui reserva (RF-004)
        mockMvc.perform(get("/api/hospedes")
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItems((int) hospedeComReservaId, (int) hospedeSemReservaId)));

        // Criar reserva de 10/05 a 13/05 (3 diarias x 250.00 = 750.00) (RF-003)
        var reservaReq = new ReservaRequest(
                hospedeComReservaId,
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 5, 13),
                new BigDecimal("250.00"),
                FormaPagamento.CARTAO_CREDITO
        );
        var reservaRes = mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reservaReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valorTotal").value(750.00))
                .andExpect(jsonPath("$.quantidadeDiarias").value(3))
                .andExpect(jsonPath("$.numeroReserva", matchesPattern("^\\d{10}$")))
                .andExpect(jsonPath("$.hospedeNomeCompleto").value("Carla Mendes"))
                .andReturn();

        JsonNode reservaJson = objectMapper.readTree(reservaRes.getResponse().getContentAsString());
        long reservaId = reservaJson.get("id").asLong();
        String numeroReserva = reservaJson.get("numeroReserva").asText();

        // Busca por numero da reserva (termo numerico) (RF-004)
        mockMvc.perform(get("/api/reservas")
                        .param("termo", numeroReserva)
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].numeroReserva").value(numeroReserva));

        // Busca por sobrenome parcial case-insensitive (RF-004)
        mockMvc.perform(get("/api/reservas")
                        .param("termo", "mend")
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].hospedeSobrenome").value("Mendes"));

        mockMvc.perform(get("/api/hospedes")
                        .param("termo", "bevil")
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sobrenome").value("Bevilacqua"));

        // Edicao da reserva recalcula valorTotal mantendo numeroReserva (RF-003)
        var updateReserva = new ReservaRequest(
                hospedeComReservaId,
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 5, 15),
                new BigDecimal("300.00"),
                FormaPagamento.PIX
        );
        mockMvc.perform(put("/api/reservas/" + reservaId)
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReserva)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroReserva").value(numeroReserva))
                .andExpect(jsonPath("$.quantidadeDiarias").value(5))
                .andExpect(jsonPath("$.valorTotal").value(1500.00));

        // Excluir hospede com reserva vinculada deve falhar com 409 Conflict (RF-002)
        mockMvc.perform(delete("/api/hospedes/" + hospedeComReservaId)
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        // Apos excluir a reserva, exclusao do hospede deve funcionar (204)
        mockMvc.perform(delete("/api/reservas/" + reservaId)
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/hospedes/" + hospedeComReservaId)
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("RI-004 / RI-003: Datas invalidas, valorDiaria negativo retornam 400 e entrada SQLi e segura")
    void deveRejeitarDatasInvalidasValorNegativoETolerarEntradaSQLi() throws Exception {
        long hospedeId = criarHospede("Diego", "Ferreira");

        // dataSaida <= dataEntrada -> 400
        var datasInvalidas = new ReservaRequest(
                hospedeId,
                LocalDate.of(2026, 8, 10),
                LocalDate.of(2026, 8, 10),
                new BigDecimal("250.00"),
                FormaPagamento.DINHEIRO
        );
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(datasInvalidas)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        // valorDiaria <= 0 -> 400
        var diariaNegativa = new ReservaRequest(
                hospedeId,
                LocalDate.of(2026, 8, 10),
                LocalDate.of(2026, 8, 12),
                new BigDecimal("-50.00"),
                FormaPagamento.BOLETO
        );
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(diariaNegativa)))
                .andExpect(status().isBadRequest());

        // Tentativa de SQL Injection na busca retorna 200 [] sem erro SQL (RI-003)
        mockMvc.perform(get("/api/hospedes")
                        .param("termo", "' OR '1'='1")
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}

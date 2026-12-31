package br.com.bevilacqua.hotelalura.integration;

import br.com.bevilacqua.hotelalura.domain.usuario.AtualizarStatusUsuarioRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.CriarUsuarioRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.LoginRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.Role;
import br.com.bevilacqua.hotelalura.infra.security.TokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthAndUsuariosIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TokenService tokenService;

    private String loginComo(String email, String senha) throws Exception {
        var result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, senha))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    @DisplayName("RF-001 / RI-001: Login do gerente seed retorna 200, JWT com id/nome/role e nunca expoe senha")
    void deveAutenticarGerenteSeedSemExporSenha() throws Exception {
        var result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("gerente@hotelalura.com", "Gerente@2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.usuario.nome").value("Gerente Hotel Alura"))
                .andExpect(jsonPath("$.usuario.role").value("GERENTE"))
                .andExpect(jsonPath("$.usuario.senha").doesNotExist())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("Gerente@2026").doesNotContain("$2a$");

        String token = objectMapper.readTree(body).get("token").asText();
        var decoded = tokenService.validarToken(token);
        assertThat(decoded.getClaim("id").asLong()).isPositive();
        assertThat(decoded.getClaim("nome").asString()).isEqualTo("Gerente Hotel Alura");
        assertThat(decoded.getClaim("role").asString()).isEqualTo("GERENTE");
    }

    @Test
    @DisplayName("RF-001: Login com senha incorreta retorna 401 em ProblemDetail")
    void deveRejeitarLoginComSenhaIncorreta() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("gerente@hotelalura.com", "SenhaErrada99"))))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("RF-001 / RI-002: GERENTE cria FUNCIONARIO, mas FUNCIONARIO recebe 403 ao chamar /api/usuarios")
    void devePermitirGerenteCriarFuncionarioEBloquearFuncionarioCom403() throws Exception {
        String tokenGerente = loginComo("gerente@hotelalura.com", "Gerente@2026");

        var novoFunc = new CriarUsuarioRequest("Lucas Recepção", "lucas@hotelalura.com", "Func@2026", Role.FUNCIONARIO);
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoFunc)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/usuarios/")))
                .andExpect(jsonPath("$.email").value("lucas@hotelalura.com"))
                .andExpect(jsonPath("$.role").value("FUNCIONARIO"))
                .andExpect(jsonPath("$.senha").doesNotExist());

        String tokenFunc = loginComo("lucas@hotelalura.com", "Func@2026");

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenFunc)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CriarUsuarioRequest("Outro", "outro@hotelalura.com", "Outro@2026", Role.FUNCIONARIO))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenFunc))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RF-001: Usuario desativado pelo gerente perde acesso com token antigo e nao faz login (401)")
    void deveBloquearUsuarioDesativadoCom401() throws Exception {
        String tokenGerente = loginComo("gerente@hotelalura.com", "Gerente@2026");

        var createResult = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CriarUsuarioRequest("Pedro Temp", "pedro@hotelalura.com", "Pedro@2026", Role.FUNCIONARIO))))
                .andExpect(status().isCreated())
                .andReturn();
        long funcId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        String tokenPedro = loginComo("pedro@hotelalura.com", "Pedro@2026");

        mockMvc.perform(patch("/api/usuarios/" + funcId + "/status")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AtualizarStatusUsuarioRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(get("/api/hospedes")
                        .header("Authorization", "Bearer " + tokenPedro))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("pedro@hotelalura.com", "Pedro@2026"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("RNF-001: Rotas protegidas sem token ou com token malformado retornam 401 e /v3/api-docs e publico")
    void deveRetornar401SemTokenEExporOpenApi() throws Exception {
        mockMvc.perform(get("/api/hospedes"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/api/reservas")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("bearer-key")));
    }
}

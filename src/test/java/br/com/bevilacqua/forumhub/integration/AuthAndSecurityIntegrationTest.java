package br.com.bevilacqua.forumhub.integration;

import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.repository.RespostaRepository;
import br.com.bevilacqua.forumhub.repository.TopicoRepository;
import br.com.bevilacqua.forumhub.repository.UsuarioRepository;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TopicoRepository topicoRepository;

    @Autowired
    private RespostaRepository respostaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${api.security.token.secret}")
    private String jwtSecret;

    @Value("${api.security.token.issuer}")
    private String jwtIssuer;

    @BeforeEach
    void limparBanco() {
        respostaRepository.deleteAll();
        topicoRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    @DisplayName("RF-001 & RI-001: Cadastro deve normalizar e-mail, salvar hash BCrypt e omitir senha na resposta")
    void deveCadastrarUsuarioComBcryptESemExporSenha() throws Exception {
        String payload = """
                {
                  "nome": "João Desenvolvedor",
                  "email": "JOAO.DEV@Exemplo.COM",
                  "senha": "SenhaForte123!"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.id").isNumber())
                .andExpect(jsonPath("$.usuario.nome").value("João Desenvolvedor"))
                .andExpect(jsonPath("$.usuario.email").value("joao.dev@exemplo.com"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(content().string(not(containsString("SenhaForte123!"))))
                .andExpect(content().string(not(containsString("\"senha\""))));

        Usuario salvo = usuarioRepository.findByEmail("joao.dev@exemplo.com").orElseThrow();
        assertThat(salvo.getSenha()).isNotEqualTo("SenhaForte123!");
        assertThat(salvo.getSenha()).startsWith("$2");
        assertThat(passwordEncoder.matches("SenhaForte123!", salvo.getSenha())).isTrue();
    }

    @Test
    @DisplayName("RF-001 CA2: Cadastro com e-mail duplicado deve retornar 409 Conflict em ProblemDetail")
    void deveRetornar409AoCadastrarEmailDuplicado() throws Exception {
        String payload = """
                {
                  "nome": "Maria",
                  "email": "maria@exemplo.com",
                  "senha": "SenhaForte123!"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflito de dados"));
    }

    @Test
    @DisplayName("RF-001 & RF-005: Cadastro com dados inválidos ou JSON malformado deve retornar 400 ProblemDetail")
    void deveRetornar400ParaDadosInvalidosEJsonMalformado() throws Exception {
        String invalido = """
                {
                  "nome": "",
                  "email": "email-invalido",
                  "senha": "123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isArray());

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ json quebrado "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("JSON malformado"));
    }

    @Test
    @DisplayName("RF-001 CA3: Login válido retorna 200 com JWT e credenciais inválidas retornam 401 genérico")
    void deveAutenticarComSucessoEFalharCom401() throws Exception {
        registrarEObterToken("Carlos", "carlos@exemplo.com", "SenhaSegura123");

        String loginValido = """
                {
                  "email": "CARLOS@EXEMPLO.COM",
                  "senha": "SenhaSegura123"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginValido))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.email").value("carlos@exemplo.com"));

        String senhaIncorreta = """
                {
                  "email": "carlos@exemplo.com",
                  "senha": "SenhaErrada999"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(senhaIncorreta))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Credenciais inválidas."));
    }

    @Test
    @DisplayName("RI-002: Tokens ausentes, malformados, expirados ou de usuário excluído devem retornar 401 (nunca 500)")
    void deveRetornar401ParaTodosOsCenariosDeTokenInvalido() throws Exception {
        // 1. Sem token em /usuarios/me e em GET /topicos
        mockMvc.perform(get("/usuarios/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/topicos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. Token malformado
        mockMvc.perform(get("/usuarios/me")
                        .header("Authorization", "Bearer token-totalmente-invalido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 3. Token expirado
        String tokenExpirado = JWT.create()
                .withIssuer(jwtIssuer)
                .withSubject("alguem@exemplo.com")
                .withExpiresAt(Instant.now().minus(10, ChronoUnit.MINUTES))
                .sign(Algorithm.HMAC256(jwtSecret));

        mockMvc.perform(get("/usuarios/me")
                        .header("Authorization", "Bearer " + tokenExpirado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 4. Soft delete (RF-004): desativa usuário preservando histórico, invalida JWT e bloqueia login com 401
        String token = registrarEObterToken("Temporário", "temp@exemplo.com", "SenhaSegura123");

        mockMvc.perform(post("/topicos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Tópico histórico",
                                  "mensagem": "Deve permanecer após soft delete",
                                  "curso": "Java"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/usuarios/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        Usuario desativado = usuarioRepository.findByEmail("temp@exemplo.com").orElseThrow();
        assertThat(desativado.isAtivo()).isFalse();
        assertThat(topicoRepository.count()).isEqualTo(1);

        // Token anterior deve retornar 401
        mockMvc.perform(get("/usuarios/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Login do usuário desativado também deve retornar 401 genérico
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "temp@exemplo.com", "senha": "SenhaSegura123" }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Credenciais inválidas."));
    }

    @Test
    @DisplayName("RF-004: Usuário deve consultar perfil, atualizar nome/senha com BCrypt e logar apenas com nova senha")
    void deveGerenciarProprioPerfilEAtualizarSenha() throws Exception {
        String token = registrarEObterToken("Beatriz", "bia@exemplo.com", "SenhaAntiga123");

        mockMvc.perform(get("/usuarios/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Beatriz"))
                .andExpect(jsonPath("$.email").value("bia@exemplo.com"))
                .andExpect(content().string(not(containsString("\"senha\""))));

        String atualizacao = """
                {
                  "nome": "Beatriz Atualizada",
                  "senha": "NovaSenhaForte456!"
                }
                """;

        mockMvc.perform(put("/usuarios/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Beatriz Atualizada"));

        // Senha antiga deve falhar
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "bia@exemplo.com", "senha": "SenhaAntiga123" }
                                """))
                .andExpect(status().isUnauthorized());

        // Nova senha deve funcionar
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "bia@exemplo.com", "senha": "NovaSenhaForte456!" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    @DisplayName("RF-005: Documentação OpenAPI deve estar acessível e conter esquema bearer-key")
    void deveExporOpenApiComBearerKey() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("FórumHub API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearer-key.scheme").value("bearer"));
    }

    private String registrarEObterToken(String nome, String email, String senha) throws Exception {
        String payload = """
                {
                  "nome": "%s",
                  "email": "%s",
                  "senha": "%s"
                }
                """.formatted(nome, email, senha);

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}

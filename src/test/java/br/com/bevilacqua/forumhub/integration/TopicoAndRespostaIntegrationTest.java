package br.com.bevilacqua.forumhub.integration;

import br.com.bevilacqua.forumhub.repository.RespostaRepository;
import br.com.bevilacqua.forumhub.repository.TopicoRepository;
import br.com.bevilacqua.forumhub.repository.UsuarioRepository;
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
import org.springframework.test.web.servlet.MvcResult;

import java.time.Year;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TopicoAndRespostaIntegrationTest {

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

    private String tokenAutor;
    private String tokenOutroUsuario;

    @BeforeEach
    void prepararCenario() throws Exception {
        respostaRepository.deleteAll();
        topicoRepository.deleteAll();
        usuarioRepository.deleteAll();

        tokenAutor = registrarEObterToken("Alice Autora", "alice@exemplo.com", "SenhaForte123!");
        tokenOutroUsuario = registrarEObterToken("Bruno Participante", "bruno@exemplo.com", "SenhaForte123!");
    }

    @Test
    @DisplayName("RF-002: Deve criar, listar com filtros/paginação, detalhar, bloquear duplicidade e aplicar anti-IDOR")
    void deveExecutarCicloCompletoDeTopicosEAntiIdor() throws Exception {
        long topicoId = criarTopico(tokenAutor, "Erro no Flyway", "Migration V1 falhou no MySQL 8", "Spring Boot");

        // Duplicidade deve retornar 409 Conflict
        mockMvc.perform(post("/topicos")
                        .header("Authorization", "Bearer " + tokenOutroUsuario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Erro no Flyway",
                                  "mensagem": "Migration V1 falhou no MySQL 8",
                                  "curso": "Spring Boot"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        criarTopico(tokenOutroUsuario, "Dúvida Docker", "Como configurar healthcheck?", "DevOps");

        // Listagem filtrada por curso e ano atual
        int anoAtual = Year.now().getValue();
        mockMvc.perform(get("/topicos")
                        .header("Authorization", "Bearer " + tokenAutor)
                        .param("curso", "Spring")
                        .param("ano", String.valueOf(anoAtual)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].titulo").value("Erro no Flyway"))
                .andExpect(jsonPath("$.content[0].autorNome").value("Alice Autora"))
                .andExpect(jsonPath("$.content[0].totalRespostas").value(0));

        // Detalhe existente (200) e inexistente (404)
        mockMvc.perform(get("/topicos/{id}", topicoId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(topicoId));

        mockMvc.perform(get("/topicos/{id}", 999999L)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Anti-IDOR (RI-003): outro usuário não pode editar nem excluir
        mockMvc.perform(put("/topicos/{id}", topicoId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "titulo": "Tentativa de invasão" }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(delete("/topicos/{id}", topicoId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Autor pode editar e excluir
        mockMvc.perform(put("/topicos/{id}", topicoId)
                        .header("Authorization", "Bearer " + tokenAutor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Erro no Flyway resolvido",
                                  "status": "FECHADO"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Erro no Flyway resolvido"))
                .andExpect(jsonPath("$.status").value("FECHADO"));

        mockMvc.perform(delete("/topicos/{id}", topicoId)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("RF-003 & RI-003: Deve criar, listar, editar, marcar solução apenas pelo autor do tópico e excluir respostas")
    void deveExecutarCicloCompletoDeRespostasESolucao() throws Exception {
        long topicoId = criarTopico(tokenAutor, "Como usar ProblemDetail?", "Qual configuração ativar no Spring Boot 3?", "Spring Boot");

        // Tópico inexistente deve retornar 404 (RI-005: sem resposta órfã)
        mockMvc.perform(post("/topicos/{topicoId}/respostas", 999999L)
                        .header("Authorization", "Bearer " + tokenOutroUsuario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "mensagem": "Resposta órfã" }
                                """))
                .andExpect(status().isNotFound());

        // Bruno cria resposta no tópico da Alice
        MvcResult createResp = mockMvc.perform(post("/topicos/{topicoId}/respostas", topicoId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "mensagem": "Ative spring.mvc.problemdetails.enabled=true" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.solucao").value(false))
                .andExpect(jsonPath("$.autorNome").value("Bruno Participante"))
                .andReturn();

        long respostaId = objectMapper.readTree(createResp.getResponse().getContentAsString()).get("id").asLong();

        // Listagem das respostas do tópico + verificação de contagem no tópico
        mockMvc.perform(get("/topicos/{topicoId}/respostas", topicoId)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(respostaId));

        mockMvc.perform(get("/topicos/{id}", topicoId)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRespostas").value(1));

        // Alice (autora do tópico) NÃO pode editar a resposta do Bruno (anti-IDOR)
        mockMvc.perform(put("/respostas/{id}", respostaId)
                        .header("Authorization", "Bearer " + tokenAutor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "mensagem": "Edição indevida" }
                                """))
                .andExpect(status().isForbidden());

        // Bruno (autor da resposta) pode editar sua própria resposta
        mockMvc.perform(put("/respostas/{id}", respostaId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "mensagem": "Ative spring.mvc.problemdetails.enabled=true e use @RestControllerAdvice." }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem").value("Ative spring.mvc.problemdetails.enabled=true e use @RestControllerAdvice."));

        // Bruno NÃO pode marcar a própria resposta como solução (apenas autora do tópico pode)
        mockMvc.perform(patch("/respostas/{id}/solucao", respostaId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario))
                .andExpect(status().isForbidden());

        // Alice (autora do tópico) marca resposta 1 como solução -> solucao=true e tópico vira RESPONDIDO
        mockMvc.perform(patch("/respostas/{id}/solucao", respostaId)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solucao").value(true));

        mockMvc.perform(get("/topicos/{id}", topicoId)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESPONDIDO"));

        // Segunda resposta marcada como solução deve desmarcar automaticamente a primeira (apenas 1 solução por tópico)
        MvcResult createResp2 = mockMvc.perform(post("/topicos/{topicoId}/respostas", topicoId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "mensagem": "Segunda resposta ainda mais completa." }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long respostaId2 = objectMapper.readTree(createResp2.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/respostas/{id}/solucao", respostaId2)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solucao").value(true));

        mockMvc.perform(get("/topicos/{topicoId}/respostas", topicoId)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(respostaId))
                .andExpect(jsonPath("$.content[0].solucao").value(false))
                .andExpect(jsonPath("$.content[1].id").value(respostaId2))
                .andExpect(jsonPath("$.content[1].solucao").value(true));

        // Fechar o tópico deve bloquear novas respostas com 409 Conflict
        mockMvc.perform(put("/topicos/{id}", topicoId)
                        .header("Authorization", "Bearer " + tokenAutor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "FECHADO" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FECHADO"));

        mockMvc.perform(post("/topicos/{topicoId}/respostas", topicoId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "mensagem": "Tentando responder tópico fechado" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Alice não pode excluir resposta do Bruno; Bruno pode excluir
        mockMvc.perform(delete("/respostas/{id}", respostaId)
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/respostas/{id}", respostaId)
                        .header("Authorization", "Bearer " + tokenOutroUsuario))
                .andExpect(status().isNoContent());
    }

    private long criarTopico(String token, String titulo, String mensagem, String curso) throws Exception {
        MvcResult result = mockMvc.perform(post("/topicos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "%s",
                                  "mensagem": "%s",
                                  "curso": "%s"
                                }
                                """.formatted(titulo, mensagem, curso)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("ABERTO"))
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String registrarEObterToken(String nome, String email, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "%s",
                                  "email": "%s",
                                  "senha": "%s"
                                }
                                """.formatted(nome, email, senha)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}

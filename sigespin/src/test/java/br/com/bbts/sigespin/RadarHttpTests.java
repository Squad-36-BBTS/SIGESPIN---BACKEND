package br.com.bbts.sigespin;

import br.com.bbts.sigespin.model.entity.Usuario;
import br.com.bbts.sigespin.model.enums.PerfilUsuario;
import br.com.bbts.sigespin.repository.seguranca.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Leituras do radar: no cadastro (notas da IA), pela rota própria e junto com a avaliação de TRL. */
@SpringBootTest(properties = {
        "spring.datasource.username=${SIGESPIN_TEST_DB_USER:postgres}",
        "spring.datasource.password=${SIGESPIN_TEST_DB_PASSWORD:}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.security.jwt.secret=local-test-secret-key-that-is-long-enough-32-bytes"
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "SIGESPIN_TEST_DB_URL", matches = ".+")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RadarHttpTests {
    private static final String SCHEMA = "radar_" + UUID.randomUUID().toString().replace("-", "");
    private static final Path ARQUIVOS = Path.of(System.getProperty("java.io.tmpdir"), SCHEMA);
    private static final String SENHA = "Senha-Teste-123";
    private static final byte[] PDF = "%PDF-1.7\n%%EOF".getBytes();
    private static final Map<String, Object> NOTAS_IA = Map.of("negocio", 2.5, "produto", 1.25, "time", 3, "receita", 0.5);

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;

    private long projeto;
    private String tDem, tAna, tEsp;

    @DynamicPropertySource
    static void configurar(DynamicPropertyRegistry registro) {
        registro.add("app.arquivos.tipo", () -> "LOCAL");
        registro.add("app.arquivos.diretorio", ARQUIVOS::toString);
        String url = System.getenv("SIGESPIN_TEST_DB_URL");
        registro.add("spring.datasource.url", () -> url + (url.contains("?") ? "&" : "?") + "currentSchema=" + SCHEMA);
        registro.add("spring.flyway.schemas", () -> SCHEMA);
        registro.add("spring.flyway.default-schema", () -> SCHEMA);
    }

    @AfterAll
    void encerrar() throws Exception {
        try (var conexao = DriverManager.getConnection(System.getenv("SIGESPIN_TEST_DB_URL"),
                System.getenv().getOrDefault("SIGESPIN_TEST_DB_USER", "postgres"),
                System.getenv().getOrDefault("SIGESPIN_TEST_DB_PASSWORD", ""));
             var statement = conexao.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        }
        if (Files.exists(ARQUIVOS)) {
            try (var caminhos = Files.walk(ARQUIVOS)) {
                for (var caminho : caminhos.sorted(Comparator.reverseOrder()).toList()) Files.delete(caminho);
            }
        }
    }

    @BeforeAll
    void preparar() throws Exception {
        usuario("dem", PerfilUsuario.DEMANDANTE);
        usuario("ana", PerfilUsuario.ANALISTA);
        usuario("esp", PerfilUsuario.ESPECIALISTA);
        tDem = login("dem");
        tAna = login("ana");
        tEsp = login("esp");
    }

    @Test
    void cadastroComNotasDaIaGravaALeituraInicialEOPainelUsa() throws Exception {
        long id = demanda("Com radar", NOTAS_IA);
        JsonNode leituras = api(HttpMethod.GET, "/api/projetos/" + id + "/avaliacoes-radar", tDem, null, 200);
        assertEquals(1, leituras.size());
        assertEquals("INICIAL", leituras.get(0).get("tipoLeitura").asText());
        assertEquals(2.5, leituras.get(0).get("scoreNegocio").asDouble());
        assertEquals(1.25, leituras.get(0).get("scoreProduto").asDouble());

        JsonNode detalhe = api(HttpMethod.GET, "/api/projetos/" + id, tAna, null, 200);
        assertEquals(1, detalhe.get("avaliacoesRadar").size());
        JsonNode painel = api(HttpMethod.GET, "/api/dashboard/metricas", tAna, null, 200);
        assertTrue(painel.toString().contains("radarMedioInicial"));
    }

    @Test
    void rotaPropriaCriaInicialDepoisAtualERecusaSegundaInicial() throws Exception {
        long id = demanda("Sem radar", null);
        String rota = "/api/projetos/" + id + "/avaliacoes-radar";
        assertEquals(0, api(HttpMethod.GET, rota, tAna, null, 200).size());

        assertEquals("INICIAL", api(HttpMethod.POST, rota, tAna, NOTAS_IA, 201).get("tipoLeitura").asText());
        assertEquals("ATUAL", api(HttpMethod.POST, rota, tEsp,
                Map.of("negocio", 3, "produto", 2, "time", 3, "receita", 1), 201).get("tipoLeitura").asText());
        assertEquals("REGRA_NEGOCIO", api(HttpMethod.POST, rota, tAna, Map.of("tipoLeitura", "INICIAL",
                "negocio", 1, "produto", 1, "time", 1, "receita", 1), 422).get("codigo").asText());

        JsonNode leituras = api(HttpMethod.GET, rota, tDem, null, 200);
        assertEquals(2, leituras.size());
        assertEquals("ATUAL", leituras.get(0).get("tipoLeitura").asText(), "mais recente primeiro");
    }

    @Test
    void avaliacaoDeTrlPodeTrazerOradar() throws Exception {
        long id = demanda("TRL com radar", NOTAS_IA);
        long evidencia = enviar(id, tAna);
        api(HttpMethod.POST, "/api/projetos/" + id + "/avaliacoes-trl", tAna, Map.of("nivel", 3,
                "justificativa", "Prova em bancada", "evidenciaIds", List.of(evidencia),
                "radar", Map.of("negocio", 3.5, "produto", 2, "time", 3, "receita", 1)), 201);
        JsonNode leituras = api(HttpMethod.GET, "/api/projetos/" + id + "/avaliacoes-radar", tAna, null, 200);
        assertEquals(2, leituras.size());
        assertEquals("ATUAL", leituras.get(0).get("tipoLeitura").asText());
        assertEquals(3.5, leituras.get(0).get("scoreNegocio").asDouble());
    }

    @Test
    void conversaoDeRecomendacaoTambemGravaAInicial() throws Exception {
        long dem = usuarios.findByEmailIgnoreCase("dem@radar.teste").orElseThrow().getId();
        long recomendacao = api(HttpMethod.POST, "/api/recomendacoes", tEsp, Map.of("destinatarioId", dem,
                "titulo", "Sugestão", "descricao", "Sugestão fictícia"), 201).get("id").asLong();
        long id = api(HttpMethod.POST, "/api/recomendacoes/" + recomendacao + "/conversao", tDem, Map.of(
                "titulo", "Convertida", "descricaoDor", "Dor fictícia", "origem", "ESPONTANEA",
                "areaDemandanteId", 1, "trlInicialDeclarado", 2, "radarInicial", NOTAS_IA), 200)
                .get("projetoId").asLong();
        assertEquals("INICIAL", api(HttpMethod.GET, "/api/projetos/" + id + "/avaliacoes-radar", tDem, null, 200)
                .get(0).get("tipoLeitura").asText());
    }

    @Test
    void notasForaDaEscalaEPerfilErradoSaoRecusados() throws Exception {
        long id = demanda("Validação", null);
        String rota = "/api/projetos/" + id + "/avaliacoes-radar";
        assertEquals("VALIDACAO_FALHOU", api(HttpMethod.POST, rota, tAna,
                Map.of("negocio", 4.5, "produto", 1, "time", 1, "receita", 1), 400).get("codigo").asText());
        assertEquals("VALIDACAO_FALHOU", api(HttpMethod.POST, rota, tAna,
                Map.of("negocio", 1, "produto", 1, "time", 1), 400).get("codigo").asText());
        api(HttpMethod.POST, rota, tDem, NOTAS_IA, 403);
        Map<String, Object> corpo = new java.util.HashMap<>(demandaBase("Radar inválido"));
        corpo.put("radarInicial", Map.of("negocio", -1, "produto", 1, "time", 1, "receita", 1));
        api(HttpMethod.POST, "/api/projetos", tDem, corpo, 400);
    }

    private long demanda(String titulo, Map<String, Object> radar) throws Exception {
        Map<String, Object> corpo = new java.util.HashMap<>(demandaBase(titulo));
        if (radar != null) corpo.put("radarInicial", radar);
        return api(HttpMethod.POST, "/api/projetos", tDem, corpo, 201).get("id").asLong();
    }

    private static Map<String, Object> demandaBase(String titulo) {
        return Map.of("titulo", titulo, "descricaoDor", "Dor fictícia de teste", "origem", "ESPONTANEA",
                "areaDemandanteId", 1, "trlInicialDeclarado", 2);
    }

    private long enviar(long projeto, String token) throws Exception {
        var resposta = mvc.perform(multipart("/api/projetos/" + projeto + "/evidencias")
                        .file(new MockMultipartFile("arquivo", "trl.pdf", "application/pdf", PDF))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated()).andReturn().getResponse();
        return json.readTree(resposta.getContentAsByteArray()).get("id").asLong();
    }

    private JsonNode api(HttpMethod metodo, String caminho, String token, Object corpo, int esperado) throws Exception {
        var requisicao = request(metodo, caminho);
        if (token != null) requisicao.header("Authorization", "Bearer " + token);
        if (corpo != null) requisicao.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(corpo));
        var http = mvc.perform(requisicao).andReturn().getResponse();
        byte[] resposta = http.getContentAsByteArray();
        assertEquals(esperado, http.getStatus(), metodo + " " + caminho + ": " + new String(resposta,
                java.nio.charset.StandardCharsets.UTF_8));
        return resposta.length == 0 ? json.nullNode() : json.readTree(resposta);
    }

    private String login(String nome) throws Exception {
        return api(HttpMethod.POST, "/api/auth/login", null,
                Map.of("email", nome + "@radar.teste", "senha", SENHA), 200).get("token").asText();
    }

    private long usuario(String login, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setNome(login);
        usuario.setEmail(login + "@radar.teste");
        usuario.setSenhaHash(encoder.encode(SENHA));
        usuario.setPerfil(perfil);
        usuario.setAtivo(true);
        return usuarios.save(usuario).getId();
    }

}

package br.org.apae.atendimento.integration;

import br.org.apae.atendimento.AtendimentoApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "auth.mock.enabled=false"
})
class RevogacaoSessaoMultiInstanciaIntegrationTest extends AbstractIntegrationTest {

    private static final String SEGREDO = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String CPF = "000.000.010-82";
    private static final String CPF_DIGITOS = "00000001082";
    private static final String SENHA = "senhaForte123";
    private static final String NOVA_SENHA = "novaSenha456";

    @LocalServerPort
    private int portaA;

    @Autowired
    private Environment environment;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    private ConfigurableApplicationContext instanciaB;
    private int portaB;
    private UUID usuarioId;
    private String email;

    @BeforeAll
    void subirSegundaInstancia() {
        instanciaB = subirInstancia();
        portaB = portaDe(instanciaB);
    }

    @AfterAll
    void derrubarSegundaInstancia() {
        if (instanciaB != null) {
            instanciaB.close();
        }
    }

    @BeforeEach
    void limparSessoes() {
        jdbcTemplate.update("DELETE FROM atendimento.sessao_revogada");
        jdbcTemplate.update("DELETE FROM atendimento.sessao_corte_profissional");
    }

    @AfterEach
    void removerProfissional() {
        if (usuarioId != null) {
            jdbcTemplate.update("DELETE FROM apae_geral.profissionais_da_saude WHERE usuario_id = ?", usuarioId);
            jdbcTemplate.update("DELETE FROM apae_geral.usuarios WHERE id = ?", usuarioId);
            usuarioId = null;
        }
    }

    @Test
    @DisplayName("Logout deve invalidar o token em outra instancia e apos reinicio, sem afetar outra sessao")
    void logoutDeveInvalidarTokenEmOutraInstanciaEAposReinicio() throws Exception {
        criarProfissional(false);
        String token = login(portaA, SENHA);
        String outraSessao = login(portaB, SENHA);

        assertEquals(200, me(portaA, token));
        assertEquals(200, me(portaB, token));

        assertEquals(200, post(portaA, "/auth/logout", "", token).statusCode());

        assertEquals(401, me(portaA, token));
        assertEquals(401, me(portaB, token));
        assertEquals(200, me(portaA, outraSessao));
        assertEquals(200, me(portaB, outraSessao));

        ConfigurableApplicationContext reiniciada = subirInstancia();
        try {
            assertEquals(401, me(portaDe(reiniciada), token));
            assertEquals(200, me(portaDe(reiniciada), outraSessao));
        } finally {
            reiniciada.close();
        }
    }

    @Test
    @DisplayName("Recuperacao de senha deve invalidar sessoes anteriores em todas as instancias e permitir novo login")
    void recuperacaoDeSenhaDeveInvalidarSessoesAnteriores() throws Exception {
        criarProfissional(false);
        String antigo = login(portaA, SENHA);
        String antigoNaB = login(portaB, SENHA);
        assertEquals(200, me(portaB, antigo));

        Thread.sleep(1100);

        String corpo = "{\"email\":\"" + email + "\",\"cpf\":\"" + CPF + "\",\"novaSenha\":\"" + NOVA_SENHA + "\"}";
        assertEquals(200, post(portaB, "/auth/esqueci-senha", corpo, null).statusCode());

        assertEquals(401, me(portaA, antigo));
        assertEquals(401, me(portaB, antigo));
        assertEquals(401, me(portaA, antigoNaB));
        assertEquals(401, me(portaB, antigoNaB));

        String novo = login(portaA, NOVA_SENHA);
        assertEquals(200, me(portaA, novo));
        assertEquals(200, me(portaB, novo));
    }

    @Test
    @DisplayName("Redefinicao no primeiro acesso deve invalidar sessoes anteriores e devolver cookie valido")
    void redefinicaoNoPrimeiroAcessoDeveInvalidarSessoesAnteriores() throws Exception {
        criarProfissional(true);
        String antigo = login(portaA, CPF_DIGITOS);
        String outraSessao = login(portaB, CPF_DIGITOS);

        Thread.sleep(1100);

        HttpResponse<String> resposta = post(portaA, "/auth/redefinir-senha",
                "{\"novaSenha\":\"" + NOVA_SENHA + "\"}", antigo);
        assertEquals(200, resposta.statusCode());
        String novo = tokenDe(resposta);

        assertEquals(401, me(portaA, antigo));
        assertEquals(401, me(portaB, antigo));
        assertEquals(401, me(portaA, outraSessao));
        assertEquals(401, me(portaB, outraSessao));
        assertEquals(200, me(portaA, novo));
        assertEquals(200, me(portaB, novo));
    }

    private ConfigurableApplicationContext subirInstancia() {
        return new SpringApplicationBuilder(AtendimentoApplication.class).run(
                "--spring.profiles.active=test",
                "--server.port=0",
                "--spring.datasource.url=" + environment.getProperty("spring.datasource.url"),
                "--spring.datasource.username=" + environment.getProperty("spring.datasource.username"),
                "--spring.datasource.password=" + environment.getProperty("spring.datasource.password"),
                "--spring.datasource.driver-class-name=" + environment.getProperty("spring.datasource.driver-class-name"),
                "--jwt.secret=" + SEGREDO,
                "--auth.mock.enabled=false",
                "--spring.main.banner-mode=off"
        );
    }

    private int portaDe(ConfigurableApplicationContext contexto) {
        return Integer.parseInt(contexto.getEnvironment().getProperty("local.server.port"));
    }

    private void criarProfissional(boolean primeiroAcesso) {
        usuarioId = UUID.randomUUID();
        email = "sessao-" + usuarioId + "@teste.local";
        String hash = passwordEncoder.encode(primeiroAcesso ? CPF_DIGITOS : SENHA);

        jdbcTemplate.update(
                "INSERT INTO apae_geral.usuarios (id, nome_completo, email, senha, cargo, cpf, primeiro_acesso) "
                        + "VALUES (?, ?, ?, ?, 'ATENDIMENTO', ?, ?)",
                usuarioId, "Profissional Sessao", email, hash, CPF, primeiroAcesso);
        jdbcTemplate.update(
                "INSERT INTO apae_geral.profissionais_da_saude (id, usuario_id, ativo, documento_profissional, area_de_atendimento) "
                        + "VALUES (?, ?, TRUE, ?, 'Psicologia')",
                usuarioId, usuarioId, "CRP-" + usuarioId);
    }

    private String login(int porta, String senha) throws Exception {
        HttpResponse<String> resposta = post(porta, "/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + senha + "\"}", null);
        assertEquals(200, resposta.statusCode());
        return tokenDe(resposta);
    }

    private int me(int porta, String token) throws Exception {
        HttpRequest requisicao = HttpRequest.newBuilder(URI.create(base(porta) + "/auth/me"))
                .header("Cookie", "token=" + token)
                .GET()
                .build();
        return http.send(requisicao, HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private HttpResponse<String> post(int porta, String caminho, String corpo, String token) throws Exception {
        HttpRequest.Builder requisicao = HttpRequest.newBuilder(URI.create(base(porta) + caminho))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo));
        if (token != null) {
            requisicao.header("Cookie", "token=" + token);
        }
        return http.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String tokenDe(HttpResponse<String> resposta) {
        String cookie = resposta.headers().firstValue("Set-Cookie")
                .orElseThrow(() -> new AssertionError("Resposta sem Set-Cookie"));
        return cookie.substring("token=".length(), cookie.indexOf(';'));
    }

    private String base(int porta) {
        return "http://localhost:" + porta + "/atendimento";
    }
}

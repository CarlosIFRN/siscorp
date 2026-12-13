
package com.example.demo;

import com.example.demo.dto.UsuarioRequestDTO;
import com.example.demo.model.Empresa;
import com.example.demo.model.TipoUsuario;
import com.example.demo.model.Usuario;
import com.example.demo.repository.EmpresaRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.service.UsuarioService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:postgresql://127.0.0.1:5433/cwos_test",
                "spring.datasource.username=cwos_test",
                "spring.datasource.password=cwos_test_only",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "cwos.bootstrap-admin.email=admin@test.local",
                "cwos.bootstrap-admin.password=SenhaAdmin123",
                "cwos.jwt.secret=chave-local-de-testes-CWOS-2026-comprimento-superior-a-32"
        }
)
@ActiveProfiles("db")
@Import(TestAdminBootstrap.class)
class UsuarioSecurityIntegrationTest {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private UsuarioService service;

    @Autowired
    private UsuarioRepository repository;

    @Autowired
    private EmpresaRepository empresas;

    private final HttpClient client = HttpClient.newHttpClient();

    private void autenticarAdministradorNoServico() {
        var autenticacao = new UsernamePasswordAuthenticationToken(
                "admin@test.local",
                "senha",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );

        SecurityContextHolder.getContext().setAuthentication(autenticacao);
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void autenticaUsuariosDoBancoERespeitaPapelEEstado() throws Exception {

        Empresa empresa = empresas.findAll()
                .stream()
                .findFirst()
                .orElseThrow();

        autenticarAdministradorNoServico();

        var funcionarioCriado = service.criar(new UsuarioRequestDTO(
                "Funcionario",
                "funcionario@test.local",
                "SenhaFunc123",
                "84999990000",
                TipoUsuario.Funcionario,
                empresa.getIdEmpresa()
        ));

        assertEquals(401, get("/api/auth/me", null).statusCode());

        assertEquals(
                401,
                login("admin@test.local", "SenhaErrada").statusCode()
        );

        HttpResponse<String> respostaAdmin =
                login("admin@test.local", "SenhaAdmin123");

        assertEquals(200, respostaAdmin.statusCode());

        String tokenAdmin = extrairCampoJson(
                respostaAdmin.body(),
                "accessToken"
        );

        String tipoTokenAdmin = extrairCampoJson(
                respostaAdmin.body(),
                "tokenType"
        );

        assertNotNull(tokenAdmin);
        assertFalse(tokenAdmin.isBlank());
        assertEquals("Bearer", tipoTokenAdmin);

        assertEquals(
                200,
                get("/api/auth/me", tokenAdmin).statusCode()
        );

        assertEquals(
                200,
                get("/api/usuarios", tokenAdmin).statusCode()
        );

        HttpResponse<String> respostaFuncionario =
                login("funcionario@test.local", "SenhaFunc123");

        assertEquals(200, respostaFuncionario.statusCode());

        String tokenFuncionario = extrairCampoJson(
                respostaFuncionario.body(),
                "accessToken"
        );

        assertEquals(
                200,
                get("/api/auth/me", tokenFuncionario).statusCode()
        );

        assertEquals(
                403,
                get("/api/usuarios", tokenFuncionario).statusCode()
        );

        autenticarAdministradorNoServico();

        service.desativar(funcionarioCriado.id());

        assertEquals(
                401,
                get("/api/auth/me", tokenFuncionario).statusCode()
        );

        Usuario adminPersistido = repository
                .findByEmailUsuario("admin@test.local")
                .orElseThrow();

        assertEquals(
                TipoUsuario.Admin,
                adminPersistido.getTipoUsuario()
        );
    }

    @Test
    void administradorConsegueCadastrarUsuariosComDiferentesPapeis() throws Exception {

        Empresa empresa = empresas.findAll()
                .stream()
                .findFirst()
                .orElseThrow();

        HttpResponse<String> respostaLogin =
                login("admin@test.local", "SenhaAdmin123");

        assertEquals(
                200,
                respostaLogin.statusCode(),
                "O administrador não conseguiu realizar o login: "
                        + respostaLogin.body()
        );

        String tokenAdmin = extrairCampoJson(
                respostaLogin.body(),
                "accessToken"
        );

        assertNotNull(tokenAdmin);
        assertFalse(tokenAdmin.isBlank());

        String corpoFuncionario = """
            {
                "nome": "Funcionario HTTP",
                "email": "funcionario.http@test.local",
                "senha": "SenhaFunc123",
                "telefone": "84999990001",
                "tipoUsuario": "Funcionario",
                "idEmpresa": %d
            }
            """.formatted(empresa.getIdEmpresa());

        HttpResponse<String> respostaFuncionario = post(
                "/api/usuarios",
                tokenAdmin,
                corpoFuncionario
        );

        assertEquals(
                201,
                respostaFuncionario.statusCode(),
                "Falha ao cadastrar funcionário: "
                        + respostaFuncionario.body()
        );

        Usuario funcionario = repository
                .findByEmailUsuario("funcionario.http@test.local")
                .orElseThrow();

        assertEquals(
                TipoUsuario.Funcionario,
                funcionario.getTipoUsuario()
        );

        String corpoCliente = """
            {
                "nome": "Cliente HTTP",
                "email": "cliente.http@test.local",
                "senha": "SenhaCli123",
                "telefone": "84999990002",
                "tipoUsuario": "Cliente",
                "idEmpresa": %d
            }
            """.formatted(empresa.getIdEmpresa());

        HttpResponse<String> respostaCliente = post(
                "/api/usuarios",
                tokenAdmin,
                corpoCliente
        );

        assertEquals(
                201,
                respostaCliente.statusCode(),
                "Falha ao cadastrar cliente: "
                        + respostaCliente.body()
        );

        Usuario cliente = repository
                .findByEmailUsuario("cliente.http@test.local")
                .orElseThrow();

        assertEquals(
                TipoUsuario.Cliente,
                cliente.getTipoUsuario()
        );
    }

    private HttpResponse<String> login(String email, String senha)
            throws Exception {

        HttpResponse<String> respostaCsrf = obterCsrf();

        assertEquals(
                204,
                respostaCsrf.statusCode(),
                "Não foi possível obter o token CSRF. Resposta: "
                        + respostaCsrf.body()
        );

        String cookieCsrf = respostaCsrf.headers()
                .allValues("Set-Cookie")
                .stream()
                .filter(valor -> valor.startsWith("XSRF-TOKEN="))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Cookie XSRF-TOKEN não encontrado. Cabeçalhos: "
                                + respostaCsrf.headers().map()
                ));

        String cookie = cookieCsrf.split(";", 2)[0];

        String tokenCsrf = cookie.substring("XSRF-TOKEN=".length());

        String json = """
                {
                    "email": "%s",
                    "senha": "%s"
                }
                """.formatted(email, senha);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://127.0.0.1:" + port + "/api/auth/login"
                ))
                .header("Content-Type", "application/json")
                .header("Cookie", cookie)
                .header("X-XSRF-TOKEN", tokenCsrf)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        return client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> get(String caminho, String token)
            throws Exception {

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + caminho))
                .GET();

        if (token != null && !token.isBlank()) {
            requestBuilder.header(
                    "Authorization",
                    "Bearer " + token
            );
        }

        return client.send(
                requestBuilder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> post(
            String caminho,
            String token,
            String json
    ) throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + caminho))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        return client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private String extrairCampoJson(String json, String campo) {
        Pattern pattern = Pattern.compile(
                "\"" + Pattern.quote(campo) + "\"\\s*:\\s*\"([^\"]*)\""
        );

        Matcher matcher = pattern.matcher(json);

        if (!matcher.find()) {
            throw new IllegalStateException(
                    "Campo '" + campo + "' não encontrado na resposta: " + json
            );
        }

        return matcher.group(1);
    }

    private HttpResponse<String> obterCsrf() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://127.0.0.1:" + port + "/api/auth/csrf"
                ))
                .GET()
                .build();

        return client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }
}

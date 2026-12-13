
package com.example.demo;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:postgresql://127.0.0.1:5433/cwos_test",
                "spring.datasource.username=cwos_test",
                "spring.datasource.password=cwos_test_only",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "cwos.bootstrap-admin.email=admin@agenda.local",
                "cwos.bootstrap-admin.password=SenhaAdmin123",
                "cwos.jwt.secret=chave-exclusiva-de-teste-cwos-2026-com-mais-de-32-bytes",
                "cwos.auth.secure-cookie=false"
        }
)
@ActiveProfiles("db")
@Import(TestAdminBootstrap.class)
class AgendamentoIntegrationTest {

    private static final String SENHA_FUNCIONARIO = "SenhaFunc123";
    private static final String SENHA_CLIENTE = "SenhaCliente123";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void crudValidaReferenciasEPermissoes() throws Exception {

        // 1. Preparar empresa, cliente, veículo e serviço.

        jdbc.update(
                "INSERT INTO empresas (nome_empresa, cnpj) VALUES (?, ?)",
                "Empresa Teste Agendamentos",
                "11.111.111/0001-11"
        );

        Integer empresa = jdbc.queryForObject(
                "SELECT id_empresa FROM empresas WHERE cnpj = ?",
                Integer.class,
                "11.111.111/0001-11"
        );

        jdbc.update(
                "INSERT INTO clientes (nome_cliente, email_cliente, telefone_cliente, id_empresa) "
                        + "VALUES (?, ?, ?, ?)",
                "Cliente Teste",
                "cliente@agenda.local",
                "84999990001",
                empresa
        );

        Integer cliente = jdbc.queryForObject(
                "SELECT id_cliente FROM clientes WHERE email_cliente = ?",
                Integer.class,
                "cliente@agenda.local"
        );

        jdbc.update(
                "INSERT INTO veiculos "
                        + "(placa_veiculo, marca, modelo_veiculo, ano, cor, tipo_veiculo, "
                        + "observacoes, ativo, id_cliente) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                "ABC1234",
                "Marca",
                "Modelo",
                2025,
                "Preto",
                "CARRO",
                "Veículo de teste",
                true,
                cliente
        );

        Integer veiculo = jdbc.queryForObject(
                "SELECT id_veiculo FROM veiculos WHERE placa_veiculo = ?",
                Integer.class,
                "ABC1234"
        );

        jdbc.update(
                "INSERT INTO servicos "
                        + "(id_empresa, nome_servico, valor, duracao_minutos, ativo) "
                        + "VALUES (?, ?, ?, ?, ?)",
                empresa,
                "Lavagem Teste",
                new BigDecimal("50.00"),
                60,
                true
        );

        Integer servico = jdbc.queryForObject(
                "SELECT id_servico FROM servicos WHERE nome_servico = ?",
                Integer.class,
                "Lavagem Teste"
        );

        // 2. Criar funcionário e cliente como usuários para testar permissões.

        jdbc.update(
                "INSERT INTO usuarios "
                        + "(nome_usuario, email_usuario, senha_hash, telefone, ativo, tipo_usuario, id_empresa) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                "Funcionário Teste",
                "funcionario@agenda.local",
                passwordEncoder.encode(SENHA_FUNCIONARIO),
                "84999990000",
                true,
                "Funcionario",
                empresa
        );

        jdbc.update(
                "INSERT INTO usuarios "
                        + "(nome_usuario, email_usuario, senha_hash, telefone, ativo, tipo_usuario, id_empresa) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                "Cliente Teste",
                "cliente@agenda.local",
                passwordEncoder.encode(SENHA_CLIENTE),
                "84999990001",
                true,
                "Cliente",
                empresa
        );

        // 3. Obter tokens JWT dos usuários.

        String tokenAdmin = login("admin@agenda.local", "SenhaAdmin123");
        String tokenFuncionario = login("funcionario@agenda.local", SENHA_FUNCIONARIO);
        String tokenCliente = login("cliente@agenda.local", SENHA_CLIENTE);

        String corpo = "{\"idVeiculo\":" + veiculo
                + ",\"idServico\":" + servico
                + ",\"dataHora\":\"2030-02-10T13:00:00\"}";

        // 4. Verificar autenticação e permissões.

        assertEquals(
                401,
                enviar("GET", "/api/agendamentos", null, null).statusCode()
        );

        assertEquals(
                403,
                enviar("GET", "/api/agendamentos", null, tokenCliente).statusCode()
        );

        String veiculoInexistente = corpo.replace(
                "\"idVeiculo\":" + veiculo,
                "\"idVeiculo\":999999"
        );

        assertEquals(
                400,
                enviar("POST", "/api/agendamentos", veiculoInexistente, tokenAdmin).statusCode()
        );

        // 5. Criar agendamento com funcionário.

        HttpResponse<String> criado = enviar(
                "POST",
                "/api/agendamentos",
                corpo,
                tokenFuncionario
        );

        assertEquals(201, criado.statusCode(), criado.body());
        assertTrue(criado.body().contains("\"status\":\"AGENDADO\""));

        String localizacao = criado.headers()
                .firstValue("Location")
                .orElseThrow();

        // 6. Consultar agendamento criado.

        assertEquals(
                200,
                enviar("GET", localizacao, null, tokenFuncionario).statusCode()
        );

        assertEquals(
                1,
                contar(enviar(
                        "GET",
                        "/api/agendamentos?data=2030-02-10",
                        null,
                        tokenAdmin
                ).body())
        );

        assertEquals(
                0,
                contar(enviar(
                        "GET",
                        "/api/agendamentos?data=2030-02-11",
                        null,
                        tokenAdmin
                ).body())
        );

        // 7. Atualizar agendamento como administrador.

        String atualizado = corpo
                .replace("13:00:00", "14:00:00")
                .replace("}", ",\"status\":\"EM_LAVAGEM\"}");

        HttpResponse<String> edicao = enviar(
                "PUT",
                localizacao,
                atualizado,
                tokenAdmin
        );

        assertEquals(200, edicao.statusCode(), edicao.body());
        assertTrue(edicao.body().contains("\"status\":\"EM_LAVAGEM\""));
        assertTrue(edicao.body().contains("14:00:00"));

        // 8. Excluir agendamento.

        assertEquals(
                204,
                enviar("DELETE", localizacao, null, tokenAdmin).statusCode()
        );

        assertEquals(
                404,
                enviar("GET", localizacao, null, tokenAdmin).statusCode()
        );

        // 9. Verificar que serviço inativo não permite novo agendamento.

        jdbc.update(
                "UPDATE servicos SET ativo = false WHERE id_servico = ?",
                servico
        );

        assertEquals(
                400,
                enviar("POST", "/api/agendamentos", corpo, tokenAdmin).statusCode()
        );
    }

    private String login(String email, String senha) throws Exception {

        HttpRequest requisicaoCsrf = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + "/api/auth/csrf"))
                .GET()
                .build();

        HttpResponse<String> respostaCsrf = client.send(
                requisicaoCsrf,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(204, respostaCsrf.statusCode());

        String cookie = respostaCsrf.headers()
                .allValues("Set-Cookie")
                .stream()
                .filter(valor -> valor.startsWith("XSRF-TOKEN="))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Cookie CSRF não recebido"));

        String valorCookie = cookie.substring(
                "XSRF-TOKEN=".length(),
                cookie.indexOf(';') >= 0 ? cookie.indexOf(';') : cookie.length()
        );

        String corpo = "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}";

        HttpRequest requisicaoLogin = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .header("Cookie", "XSRF-TOKEN=" + valorCookie)
                .header("X-XSRF-TOKEN", valorCookie)
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .build();

        HttpResponse<String> respostaLogin = client.send(
                requisicaoLogin,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, respostaLogin.statusCode(), respostaLogin.body());

        String resposta = respostaLogin.body();

        String marcador = "\"accessToken\":\"";
        int inicio = resposta.indexOf(marcador);

        assertTrue(inicio >= 0, "A resposta de login não contém accessToken: " + resposta);

        inicio += marcador.length();

        int fim = resposta.indexOf("\"", inicio);

        assertTrue(fim > inicio, "Não foi possível extrair o accessToken: " + resposta);

        return resposta.substring(inicio, fim);
    }

    private HttpResponse<String> enviar(
            String metodo,
            String caminho,
            String json,
            String token
    ) throws Exception {

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + caminho));

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        if (json != null) {
            builder.header("Content-Type", "application/json");
        }

        builder.method(
                metodo,
                json == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json)
        );

        return client.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private int contar(String json) {
        return json.equals("[]")
                ? 0
                : json.split("idAgendamento").length - 1;
    }
}

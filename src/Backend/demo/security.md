
# Segurança e Autenticação — CWOS

## 1. Objetivo

O CWOS utiliza Spring Security para controlar a autenticação dos usuários e proteger os recursos da API de acordo com seus papéis de acesso.

A implementação utiliza autenticação por e-mail e senha, tokens JWT para acesso à API e controle de permissões por papel. A autenticação HTTP Basic e o formulário de login do Spring Security estão desabilitados.

## 2. Papéis de usuário

O sistema possui três papéis definidos no enum `TipoUsuario`:

- `Cliente`: usuário com papel de cliente.
- `Funcionario`: usuário com papel de funcionário.
- `Admin`: administrador do sistema.

As permissões são verificadas pelo Spring Security. Os papéis são convertidos para autoridades no padrão `ROLE_`, como `ROLE_ADMIN` e `ROLE_FUNCIONARIO`.

## 3. Cadastro de usuários

O cadastro é realizado pelo endpoint:

`POST /api/usuarios`

Esse endpoint exige autenticação e permissão de administrador.

Os dados recebidos são definidos pelo `UsuarioRequestDTO`:

| Campo | Descrição |
|---|---|
| `nome` | Nome do usuário |
| `email` | E-mail utilizado para autenticação |
| `senha` | Senha de acesso |
| `telefone` | Telefone do usuário |
| `tipoUsuario` | Papel atribuído ao usuário |
| `idEmpresa` | Identificador da empresa vinculada |

A senha deve ter pelo menos oito caracteres. O e-mail é validado e normalizado pelo serviço antes de ser armazenado.

O serviço utiliza BCrypt para armazenar o hash da senha, em vez de guardar a senha original.

O cadastro não é público: somente um administrador autenticado pode cadastrar usuários e atribuir seus papéis.

## 4. Login

O login é realizado pelo endpoint:

`POST /api/auth/login`

O corpo da requisição utiliza os campos `email` e `senha`.

Exemplo:

```json
{
  "email": "admin@cwos.local",
  "senha": "SENHA_DO_USUARIO"
}
```

Em caso de autenticação bem-sucedida, a API retorna:

- `accessToken`: token JWT utilizado para acessar recursos protegidos.
- `tokenType`: tipo de autenticação, com valor `Bearer`.
- `expiresIn`: duração do token de acesso, em segundos.
- `usuario`: dados do usuário autenticado.

O token de acesso deve ser enviado nas requisições protegidas pelo cabeçalho:

`Authorization: Bearer TOKEN_DE_ACESSO`

As credenciais incorretas resultam em resposta HTTP `401 Unauthorized`.

## 5. JWT e sessões

A implementação utiliza tokens JWT assinados com HS256.

O token de acesso contém informações como emissor, usuário, validade, tipo do token e papéis atribuídos.

A configuração padrão define:

- Token de acesso: 15 minutos.
- Refresh token: 7 dias.

O refresh token é armazenado no servidor por meio de seu hash e enviado ao cliente em um cookie chamado `CWOS_REFRESH`.

Esse cookie utiliza as propriedades `HttpOnly` e `SameSite=Strict`. A propriedade `Secure` depende da configuração do ambiente.

O endpoint `POST /api/auth/refresh` permite renovar a sessão utilizando o refresh token.

O endpoint `POST /api/auth/logout` encerra a sessão, revogando o refresh token e limpando o cookie.

## 6. Controle de acesso

As permissões são definidas na configuração `SecurityConfig` e complementadas pelas restrições dos serviços.

| Recurso | Permissão |
|---|---|
| `GET /api/auth/csrf` | Público |
| `POST /api/auth/login` | Público |
| `POST /api/auth/refresh` | Público, com refresh token válido |
| `POST /api/auth/logout` | Público, com revogação da sessão quando aplicável |
| `/api/usuarios/**` | ADMIN |
| `/api/empresas/**` | ADMIN |
| `/api/agendamentos/**` | ADMIN ou FUNCIONARIO |
| `GET /api/servicos/ativos/**` | Público |
| `GET /api/servicos/empresa/**` | ADMIN |
| Operações de criação, atualização e exclusão de serviços | ADMIN |
| `/api/clientes/**` | ADMIN ou FUNCIONARIO |
| `/api/veiculos/**` | ADMIN ou FUNCIONARIO |
| Demais recursos protegidos | Usuário autenticado |

A autorização também é aplicada nos serviços por meio de anotações como `@PreAuthorize`.

## 7. Proteção CSRF

A aplicação utiliza `CookieCsrfTokenRepository` para proteção contra ataques Cross-Site Request Forgery (CSRF).

O endpoint:

`GET /api/auth/csrf`

disponibiliza o token CSRF para o cliente.

As operações POST relacionadas à autenticação exigem o token CSRF. O cliente deve enviar o cookie `XSRF-TOKEN` e o cabeçalho `X-XSRF-TOKEN` correspondente.

## 8. Usuários inativos

Usuários desativados não podem realizar autenticação normalmente.

A aplicação verifica a situação do usuário durante a autenticação e também considera seu estado atual na validação do acesso. A desativação de usuários revoga suas sessões.

## 9. Respostas de segurança

A API diferencia os principais erros de segurança:

- `401 Unauthorized`: usuário não autenticado ou credenciais/token inválidos.
- `403 Forbidden`: usuário autenticado, mas sem permissão para acessar o recurso.

As respostas de erro são configuradas para retornar informações em formato JSON.

## 10. Configuração de ambiente

A aplicação utiliza configurações específicas por perfil.

No ambiente local, utiliza-se banco H2 e configurações destinadas ao desenvolvimento.

No perfil `db`, a conexão utiliza PostgreSQL e as configurações de segurança devem ser fornecidas por variáveis de ambiente.

A chave JWT deve ser mantida em configuração externa e possuir pelo menos 32 bytes. Senhas, chaves e credenciais reais não devem ser publicadas no repositório.

Os valores padrão de desenvolvimento não devem ser utilizados em produção.

## 11. Classes relacionadas

As principais classes responsáveis pela implementação são:

- `SecurityConfig`: configuração do Spring Security, autenticação, JWT e autorização.
- `UsuarioDetailsService`: localização e carregamento dos usuários para autenticação.
- `AuthController`: endpoints de login, renovação, logout e consulta do usuário autenticado.
- `AuthService`: processamento da autenticação e gerenciamento de sessões.
- `TokenService`: geração e validação dos tokens.
- `UsuarioController`: endpoints de gerenciamento dos usuários.
- `UsuarioService`: criação, atualização, consulta e desativação de usuários.
- `UsuarioRequestDTO`: validação dos dados recebidos no cadastro.
- `UsuarioResponseDTO`: representação dos dados retornados pela API.
- `TipoUsuario`: definição dos papéis existentes.

## 12. Testes

A implementação possui testes de integração que verificam:

- Autenticação com credenciais válidas e inválidas.
- Acesso a recursos protegidos.
- Restrição de recursos administrativos para usuários sem o papel ADMIN.
- Criação e atualização de usuários.
- Armazenamento da senha por meio de BCrypt.
- Tratamento de e-mails duplicados.
- Desativação de usuários.
- Bloqueio de acesso após a desativação.

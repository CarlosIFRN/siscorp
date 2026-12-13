# PostgreSQL compartilhado para a demonstração

Execute **um** PostgreSQL no computador servidor, junto com o Spring Boot e o Angular. Todos os colegas abrem o frontend nesse computador pela rede; o navegador chama a mesma API, que usa o mesmo banco. O Compose não precisa rodar nos computadores dos colegas.

## Preparar o servidor (Windows com Ubuntu no WSL 2)

Instale Java 25 e Node.js 22 no Windows e Docker Engine com o plugin Compose no Ubuntu do WSL 2. O Docker Desktop não é necessário. Na raiz do repositório:

```powershell
Copy-Item .env.example .env
```

Edite `.env` e preencha `DB_PASSWORD` (senha de **conexão do PostgreSQL**, não de usuário do sistema) e `CWOS_JWT_SECRET` (ao menos 32 caracteres). `DB_PORT` é opcional e usa 5432 por padrão; se essa porta já estiver ocupada no Windows, use outra, como 5434. Não publique esse arquivo. Se você já criou um `.env` antigo, remova dele as linhas `CWOS_ADMIN_*` e `CWOS_DEMO_*_PASSWORD`; o script de inicialização recusa essas entradas.

No terminal Ubuntu, acesse a pasta do repositório em `/mnt/c/...` e mantenha esse terminal aberto enquanto o banco estiver em uso. O WSL pode encerrar a distribuição quando não há sessão aberta, mesmo com o serviço Docker ativo. Execute:

```bash
docker compose up -d --wait db
```

No PowerShell, na raiz do repositório, inicie a API:

```powershell
.\scripts\start-backend.ps1
```

Na primeira instalação, depois que a API iniciar, abra outro PowerShell na raiz e execute `./scripts/create-admin.ps1`. O comando pede o e-mail e a senha do primeiro administrador sem salvá-los em `.env`; o PostgreSQL grava apenas o hash BCrypt da senha. Execute esse comando apenas uma vez. Entre como administrador e cadastre os colegas na página Usuários.

Em outro terminal no servidor:

```powershell
cd src/Frontend
npm ci
npm start -- --host 0.0.0.0
```

Cada colega abre `http://IP_DO_SERVIDOR:4200/entrar` e entra com sua própria conta criada no PostgreSQL. Libere a porta 4200 no firewall do servidor para a rede local. A porta configurada em `DB_PORT` para o PostgreSQL fica acessível apenas no próprio servidor; o backend a utiliza em `127.0.0.1:DB_PORT`. O proxy Angular encaminha `/api/**` ao backend em `127.0.0.1:8080` no servidor.

## Dados existentes

O volume `cwos_postgres_data` mantém os dados quando o contêiner é reiniciado. **Contas do banco antigo não são copiadas automaticamente.** Cadastre os colegas novamente pela página Usuários. Evite `docker compose down -v`, pois isso apaga o volume e as contas.

O Compose centraliza as contas e os dados que já passam pela API. O formulário público, o calendário local, o Dashboard, o Pátio/OS e o Financeiro ainda têm dados guardados no navegador e exigem integração própria com a API para ficarem compartilhados.

Para conferir o banco: `docker compose ps`. Para parar: `docker compose down` (mantém o volume).

## Testes de integração

Os testes usam uma instância PostgreSQL isolada, na porta local 5433, sem volume persistente. Inicie-a antes dos testes:

```powershell
docker compose --profile test up -d --wait db-test
cd src/Backend/demo
.\mvnw.cmd test
```

O banco de teste usa credenciais fixas apenas para desenvolvimento e não fica exposto na rede. Ele é separado do banco `cwos` da equipe. Para parar, volte à raiz e execute `docker compose --profile test down`.

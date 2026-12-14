<h1 align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/brand/readme/header-escuro.svg">
    <img src="docs/brand/readme/header-claro.svg" alt="Limiar" width="660">
  </picture>
</h1>

<p align="center">
  API de autenticação com análise de risco por login, sessões revogáveis e RBAC, construída com Spring Boot 4 e Java 21.
</p>

<p align="center">
  <a href="https://github.com/devrafaelsoares/spring-app-auth/actions/workflows/ci.yml"><img src="https://github.com/devrafaelsoares/spring-app-auth/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <img src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 4.2">
  <img src="https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white" alt="PostgreSQL 16">
  <img src="https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white" alt="Redis 7">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="#início-rápido">Início rápido</a> ·
  <a href="docs/api.md">Referência da API</a> ·
  <a href="docs/risk-based-authentication.md">Autenticação baseada em risco</a> ·
  <a href="docs/configuration.md">Configuração</a> ·
  <a href="docs/architecture.md">Arquitetura</a> ·
  <a href="CONTRIBUTING.md">Contribuir</a>
</p>

---

## Visão geral

O Limiar cuida de cadastro, confirmação de conta, login e sessão de uma aplicação. A senha certa não basta para entrar: cada login é pontuado pelo contexto em que acontece (dispositivo, navegador, rede, sinais de automação e volume de falhas), e o resultado decide se o acesso entra direto, entra com aviso, pede um código por e-mail ou é negado.

O objetivo é barrar credential stuffing e ataques distribuídos por botnets sem bloquear o dono da conta. Para um contexto estranho, mas humano, o pior caso é o código por e-mail, não o bloqueio.

## Destaques

- **Login baseado em risco.** Pesos positivos e negativos somam um score por tentativa. O dono com dispositivo conhecido entra mesmo com a conta sob ataque.
- **Defesa contra botnets.** Contadores no Redis por conta, rede (/24 e /64), fingerprint de software e taxa global de falhas, em vez de um rate limit por IP que uma botnet contorna.
- **Sessões revogáveis.** Access token JWT (RS256) de 15 minutos e refresh token opaco com rotação. O logout revoga os dois.
- **Cookies seguros.** `HttpOnly`, `Secure` e `SameSite=Strict`. O refresh token só é enviado para os endpoints de autenticação.
- **RBAC.** Usuário → papel → privilégio, com autorização por método (`@PreAuthorize`).
- **Confirmação de conta.** Link por e-mail válido por 24h, com reenvio que não revela se o e-mail existe.
- **Senhas com Argon2** e proteção contra enumeração de usuários pelo tempo de resposta.
- **Auditoria.** Histórico de logins com score e motivos de cada decisão.
- **Configurável pelo `.env`**: prazos, e-mail, chaves e todos os pesos e limites do motor de risco.

## Início rápido

Requisitos: Docker com Compose v2.

```bash
git clone https://github.com/devrafaelsoares/spring-app-auth.git
cd spring-app-auth
cp .env.example .env
docker compose up -d
```

A primeira subida compila o projeto e leva alguns minutos. Acompanhe com `docker compose logs -f app` até aparecer `Started SpringBootAuthApplication`. A API fica em `http://localhost:8080`.

Crie uma conta:

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ana","username":"ana","email":"ana@example.com","password":"senha-forte-123"}'
```

O link de confirmação é enviado por e-mail. Sem SMTP configurado no `.env`, pegue o token direto no banco:

```bash
docker exec -i spring-auth-db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -tA' <<'SQL'
select c.token from users_confirmation c join users u on u.id = c.user_id where u.username = 'ana';
SQL

curl "http://localhost:8080/api/v1/auth/confirm?token=<token>"
```

Entre e use a sessão:

```bash
curl -i -c cookies.txt -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"ana","password":"senha-forte-123"}'

curl -b cookies.txt http://localhost:8080/api/v1/users/me
```

> [!NOTE]
> Os cookies saem com a flag `Secure`. O `curl` os envia para `localhost`, mas um navegador acessando por HTTP puro em outro host não. Use HTTPS fora do ambiente local.

A cada inicialização, o usuário administrador com o papel `SUPER_ADMIN` é apagado e recriado a partir das variáveis `ADMIN_*` (no Compose, o padrão é `admin` / `admin123`). Ou seja, a senha dele sempre volta para `ADMIN_PASSWORD`. Troque essas credenciais antes de qualquer uso fora da sua máquina.

## Como o login funciona

```mermaid
sequenceDiagram
    autonumber
    participant C as Cliente
    participant A as API
    participant R as Redis
    participant D as PostgreSQL

    C->>A: POST /auth/login
    Note over A: Monta o contexto do cliente<br/>IP, rede, navegador, sinais de automação
    A->>R: Lê os contadores de falha (conta, rede, software, global)
    alt Rede saturada de falhas e sem dispositivo confiável
        A-->>C: 429, antes de verificar a senha
    end
    A->>D: Verifica a senha (Argon2)
    A->>D: Compara com o histórico do usuário
    Note over A: Soma os pesos e decide
    alt Score baixo
        A-->>C: 200 com access, refresh e cookie de dispositivo
    else Score médio
        A-->>C: 200 e e-mail de "novo acesso"
    else Score alto
        A-->>C: 202 com challenge_id e código enviado por e-mail
    else Score muito alto
        A-->>C: 401 igual ao de senha errada e alerta ao dono
    end
```

Os sinais, os pesos e como calibrá-los estão em [Autenticação baseada em risco](docs/risk-based-authentication.md).

## API

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Público | Cria a conta e envia o link de confirmação |
| `GET` | `/api/v1/auth/confirm?token=` | Público | Ativa a conta |
| `POST` | `/api/v1/auth/confirm/resend` | Público | Reenvia o link de confirmação |
| `POST` | `/api/v1/auth/login` | Público | Login com análise de risco |
| `POST` | `/api/v1/auth/login/verify` | Público | Conclui um login com o código do e-mail |
| `POST` | `/api/v1/auth/refresh` | Refresh token | Renova a sessão e troca o refresh token |
| `POST` | `/api/v1/auth/logout` | Público | Revoga a sessão e remove os cookies |
| `GET` | `/api/v1/users/me` | Autenticado | Dados do usuário autenticado |
| `GET` | `/api/v1/audit/login-attempts` | `audit:log:read` | Histórico de logins com score e motivos |

A coluna Acesso traz o nome do privilégio. No Spring Security ele vira uma authority em maiúsculas (`AUDIT:LOG:READ`), que é o valor usado no `@PreAuthorize`.

Payloads, respostas e códigos de erro de cada endpoint estão na [referência da API](docs/api.md). Para testar pelo Insomnia, importe a coleção [`insomnia_endpoints.json`](insomnia_endpoints.json).

## Configuração

Toda a configuração vem de variáveis de ambiente. O Spring lê o `.env` da raiz do projeto, e variáveis do sistema têm prioridade sobre ele. Partindo do `.env.example`, os ajustes mais comuns são:

| Variável | Padrão | Para que serve |
|---|---|---|
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | Gmail SMTP | Envio de confirmação, códigos e alertas |
| `JWT_EXPIRATION` | `900000` (15 min) | Duração do access token, em milissegundos |
| `JWT_REFRESH_EXPIRATION` | `7d` | Duração do refresh token |
| `RISK_ENFORCE` | `true` | `false` liga o modo sombra: o risco é registrado, mas ninguém é barrado |
| `RISK_TRUSTED_PROXIES` | vazio | IPs dos proxies reversos cujo `X-Forwarded-For` é confiável |

A lista completa, com pesos e limites do motor de risco, está em [Configuração](docs/configuration.md). Os parâmetros do Argon2 e as flags dos cookies são fixos no `application.yml`.

> [!IMPORTANT]
> O perfil `dev` está fixo no `application.yml` e é o único que existe: porta, banco e administrador inicial só são definidos em `application-dev.yml`. Com ele, o Hibernate atualiza o schema sozinho (`ddl-auto: update`) e o SQL aparece no log. Leve isso em conta antes de implantar.

> [!WARNING]
> As chaves RSA em `src/main/resources/keys` são de desenvolvimento e estão versionadas. Em produção, gere um par novo e aponte para ele com `JWT_PRIVATE_KEY` e `JWT_PUBLIC_KEY` (por exemplo, `file:/run/secrets/private.pem`).

## Arquitetura

| Pacote | Responsabilidade |
|---|---|
| `controllers` | Endpoints REST |
| `security` | Contexto do cliente, contadores, motor de risco, código por e-mail e armazenamento de sessões |
| `config` | Cadeia de filtros do Spring Security, filtro JWT e propriedades tipadas |
| `services` | Regras de negócio: usuários, confirmação, JWT, cookies e e-mail |
| `domain` | Entidades JPA: usuário, papel, privilégio, confirmação e histórico de login |
| `repositories` | Acesso a dados com Spring Data JPA |
| `dtos` | Contratos de entrada e saída da API |
| `exceptions` | Exceções de domínio e tratamento global de erros |
| `seeders` | Criação dos papéis, privilégios e do administrador inicial na inicialização |
| `common` | Mensagens exibidas ao usuário (`SystemMessages`) |

O PostgreSQL guarda usuários, papéis e o histórico de logins. O Redis guarda o que é volátil e tem prazo: contadores de falha, códigos de verificação, refresh tokens e tokens revogados. Os contadores toleram uma queda do Redis, mas sessões e códigos dependem dele: sem Redis, o login não emite sessão.

Componentes, modelo de dados e o que acontece quando cada um cai estão em [Arquitetura](docs/architecture.md).

## Desenvolvimento

O `docker-compose.yml` sobe um ambiente de desenvolvimento com o código montado no container e recompilação automática: ao salvar um arquivo, o app reinicia em segundos.

Rodar os testes:

```bash
./gradlew test
```

A suíte cobre o motor de risco por cenários, o acesso aos endpoints protegidos (401, 403, token adulterado, revogado e conta desativada) e um fluxo completo de cadastro, login, refresh e logout contra PostgreSQL e Redis reais com Testcontainers. Esse último é pulado onde não há Docker disponível.

Com o ambiente do Compose no ar, rode os testes dentro do container:

```bash
docker exec spring-auth-app ./gradlew test --no-daemon
```

O CI executa build e testes em todo pull request e em todo push na `main`.

> [!NOTE]
> O container de desenvolvimento roda como root e escreve em `.gradle/` e `build/` no diretório montado. Depois de usá-lo, o `./gradlew` local falha com "Permissão negada". Devolva a posse dos diretórios ao seu usuário:
>
> ```bash
> sudo chown -R "$USER" .gradle build
> ```

## Produção

O `Dockerfile` gera uma imagem em dois estágios: compila o jar com JDK 21 (sem rodar os testes) e o executa com JRE 21 Alpine, como um usuário sem privilégios, na porta `8080`.

```bash
docker build -t spring-app-auth .
```

A imagem não traz o `.env` nem as variáveis de ambiente: passe-as no `docker run` ou no orquestrador, incluindo um par de chaves RSA próprio. Como ainda não há perfil de produção, a imagem sobe com o perfil `dev` (veja o aviso em [Configuração](#configuração)).

## Roadmap

- [ ] Perfil de produção, separado do `dev`
- [ ] Migrações de banco com Flyway
- [ ] Documentação OpenAPI
- [ ] Recuperação de senha por e-mail
- [ ] Detecção de reuso de refresh token por família
- [ ] Geolocalização de IP para sinais de país novo e viagem impossível
- [ ] Endpoints para o usuário listar e revogar dispositivos

## Contribuindo

Contribuições são bem-vindas. Leia o [guia de contribuição](CONTRIBUTING.md) antes de abrir um pull request.

## Segurança

Não abra issue pública para vulnerabilidades. Veja a [política de segurança](SECURITY.md).

## Licença

Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).

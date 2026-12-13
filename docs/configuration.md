# Configuração

A aplicação é configurada por variáveis de ambiente. Na inicialização, o Spring importa o arquivo `.env` da raiz do projeto (`spring.config.import: optional:file:.env[.properties]`), então o mesmo arquivo serve para o `bootRun` local e para o container de desenvolvimento.

Ordem de prioridade, da maior para a menor:

1. Variáveis de ambiente do sistema ou do container
2. Arquivo `.env`
3. Valores padrão do `application.yml`

O `.env.example` lista todas as variáveis com os valores padrão. Copie-o para `.env` e ajuste o que precisar.

## Perfil

O `application.yml` fixa o perfil `dev` (`spring.profiles.active: dev`), e ele é o único que existe. Porta, conexão com o banco e administrador inicial só são definidos em `application-dev.yml`, então outro perfil não sobe sem antes recriar essas propriedades. O perfil `dev` também liga:

- `ddl-auto: update`: o Hibernate cria e altera as tabelas sozinho, sem migrações;
- `show_sql` e `format_sql`: todo SQL executado aparece no log.

Um perfil de produção está no roadmap.

## Aplicação

| Variável | Padrão | Descrição |
|---|---|---|
| `APPLICATION_NAME` | `SpringBootAuth` | Nome da aplicação |
| `APPLICATION_PORT` | `8080` | Porta HTTP |
| `APP_HOST` | `http://localhost:8080` | URL pública da API, usada nos links de confirmação enviados por e-mail |

## Banco de dados

| Variável | Padrão | Descrição |
|---|---|---|
| `DATABASE_HOST` | `jdbc:postgresql://localhost:5432/spring_auth_db` | URL JDBC do PostgreSQL |
| `DATABASE_USERNAME` | `spring_auth_user` (`application-dev.yml`) | Usuário do banco |
| `DATABASE_PASSWORD` | senha de exemplo em `application-dev.yml` | Senha do banco |

No Compose, usuário e senha vêm do `.env` (padrão `postgres` / `postgres`) e valem tanto para o container do PostgreSQL quanto para a aplicação. A senha padrão do `application-dev.yml` está versionada: defina `DATABASE_PASSWORD` em qualquer ambiente fora da sua máquina.

## Redis

| Variável | Padrão | Descrição |
|---|---|---|
| `REDIS_HOST` | `localhost` | Host do Redis |
| `REDIS_PORT` | `6379` | Porta do Redis |

## E-mail

| Variável | Padrão | Descrição |
|---|---|---|
| `MAIL_HOST` | `smtp.gmail.com` | Servidor SMTP |
| `MAIL_PORT` | `587` | Porta SMTP (STARTTLS) |
| `MAIL_USERNAME` | vazio | Usuário e remetente |
| `MAIL_PASSWORD` | vazio | Senha ou senha de app |

Falhas de envio são registradas no log e não interrompem a requisição.

## Sessão e tokens

| Variável | Padrão | Descrição |
|---|---|---|
| `JWT_EXPIRATION` | `900000` | Duração do access token, em milissegundos (15 min) |
| `JWT_REFRESH_EXPIRATION` | `7d` | Duração do refresh token |
| `JWT_PRIVATE_KEY` | `classpath:keys/private.pem` | Chave RSA privada que assina os tokens |
| `JWT_PUBLIC_KEY` | `classpath:keys/public.pem` | Chave RSA pública que valida os tokens |

As chaves versionadas no repositório servem só para desenvolvimento. Em produção, gere um par novo e monte-o fora da imagem:

```bash
openssl genrsa -out private.pem 2048
openssl rsa -in private.pem -pubout -out public.pem
```

```bash
JWT_PRIVATE_KEY=file:/run/secrets/private.pem
JWT_PUBLIC_KEY=file:/run/secrets/public.pem
```

## Confirmação de conta

| Variável | Padrão | Descrição |
|---|---|---|
| `CONFIRMATION_TOKEN_TTL` | `24h` | Validade do link de confirmação |
| `CONFIRMATION_RESEND_INTERVAL` | `1m` | Intervalo mínimo entre dois envios para a mesma conta |

## Administrador inicial

A cada inicialização, o usuário com o e-mail `ADMIN_EMAIL` é apagado, se existir, e recriado com o papel `SUPER_ADMIN` a partir destas variáveis. Por isso, mudar a senha dele pela aplicação não dura: na próxima subida ela volta para `ADMIN_PASSWORD`.

| Variável | Padrão |
|---|---|
| `ADMIN_NAME` | `Administrador` |
| `ADMIN_USERNAME` | `admin` |
| `ADMIN_EMAIL` | `admin@email.com` |
| `ADMIN_PASSWORD` | `admin123` |

Troque a senha antes de expor a aplicação.

## Autenticação baseada em risco

O funcionamento de cada sinal e de cada decisão está em [Autenticação baseada em risco](risk-based-authentication.md).

### Geral

| Variável | Padrão | Descrição |
|---|---|---|
| `RISK_ENFORCE` | `true` | `false` liga o modo sombra: o risco é calculado e registrado, mas todo login com senha certa entra |
| `RISK_TRUSTED_PROXIES` | vazio | IPs dos proxies reversos, separados por vírgula. Só deles o `X-Forwarded-For` é aceito |
| `RISK_WINDOW` | `15m` | Janela dos contadores de falha e do limite de códigos por conta |
| `RISK_RETENTION_DAYS` | `90` | Por quantos dias o histórico de logins é mantido |
| `RISK_RETENTION_CRON` | `0 0 3 * * *` | Quando a limpeza do histórico roda |

### Faixas de decisão

| Variável | Padrão | A partir deste score |
|---|---|---|
| `RISK_THRESHOLD_NOTIFY` | `25` | Entra e recebe e-mail de novo acesso |
| `RISK_THRESHOLD_STEP_UP` | `60` | Precisa do código por e-mail |
| `RISK_THRESHOLD_DENY` | `85` | Acesso negado |

### Contadores

| Variável | Padrão | Descrição |
|---|---|---|
| `RISK_NETWORK_FAILURE_CAP` | `100` | Falhas na janela que barram a rede antes da verificação de senha |
| `RISK_ATTACK_MIN_FAILURES` | `50` | Mínimo de falhas globais para considerar um ataque em andamento |
| `RISK_ATTACK_FAILURE_RATIO` | `0.5` | Proporção de falhas sobre o total de tentativas que caracteriza o ataque |
| `RISK_ACCOUNT_FAILURES_WARNING` | `5` | Falhas na conta para o sinal "falhas recentes" |
| `RISK_ACCOUNT_FAILURES_ATTACK` | `20` | Falhas na conta para o sinal "conta sob ataque" |
| `RISK_NETWORK_USERNAMES` | `5` | Contas distintas com falha a partir da mesma rede |
| `RISK_FINGERPRINT_USERNAMES` | `20` | Contas distintas com falha a partir do mesmo software |

### Pesos

Peso negativo é evidência de que quem entra é o dono da conta; positivo, evidência contra.

| Variável | Padrão |
|---|---|
| `RISK_WEIGHT_KNOWN_DEVICE` | `-40` |
| `RISK_WEIGHT_NEW_DEVICE` | `20` |
| `RISK_WEIGHT_REGISTRATION_CONTEXT` | `-30` |
| `RISK_WEIGHT_HABITUAL_BROWSER_OS` | `-15` |
| `RISK_WEIGHT_NEW_BROWSER` | `15` |
| `RISK_WEIGHT_NEW_OS` | `10` |
| `RISK_WEIGHT_HABITUAL_NETWORK` | `-10` |
| `RISK_WEIGHT_NEW_NETWORK` | `15` |
| `RISK_WEIGHT_AUTOMATION` | `30` |
| `RISK_WEIGHT_INCONSISTENT_HEADERS` | `20` |
| `RISK_WEIGHT_ACCOUNT_FAILURES` | `20` |
| `RISK_WEIGHT_ACCOUNT_UNDER_ATTACK` | `35` |
| `RISK_WEIGHT_NETWORK_MANY_ACCOUNTS` | `30` |
| `RISK_WEIGHT_FINGERPRINT_MANY_ACCOUNTS` | `15` |
| `RISK_WEIGHT_ATTACK_MODE` | `25` |

### Código por e-mail

| Variável | Padrão | Descrição |
|---|---|---|
| `RISK_STEP_UP_CODE_TTL` | `10m` | Validade do código |
| `RISK_STEP_UP_MAX_ATTEMPTS` | `5` | Tentativas erradas antes de o desafio ser descartado |
| `RISK_STEP_UP_MAX_CHALLENGES` | `3` | Códigos por conta dentro de `RISK_WINDOW` |

### Listas

| Variável | Padrão |
|---|---|
| `RISK_LIST_BROWSERS` | `classpath:security/browsers.txt` |
| `RISK_LIST_OPERATING_SYSTEMS` | `classpath:security/operating-systems.txt` |
| `RISK_LIST_AUTOMATION_AGENTS` | `classpath:security/automation-agents.txt` |
| `RISK_LIST_IGNORED_HEADERS` | `classpath:security/ignored-headers.txt` |
| `RISK_LIST_REQUIRED_HEADERS` | `classpath:security/required-headers.txt` |

Aceitam `classpath:` ou `file:`. O formato de cada arquivo está em [Autenticação baseada em risco](risk-based-authentication.md#listas).

## Valores fixos

Estes valores ficam no `application.yml` e não têm variável de ambiente. Para mudá-los, edite o arquivo.

### Hash de senha (Argon2)

| Propriedade | Valor |
|---|---|
| `app.security.argon2.salt` | `16` |
| `app.security.argon2.hash` | `32` |
| `app.security.argon2.parallelism` | `1` |
| `app.security.argon2.iterations` | `3` |
| `app.security.argon2.memory` | `65536` (KiB, ou seja, 64 MiB por hash) |

Mudar esses valores não invalida as senhas existentes: os parâmetros usados ficam gravados em cada hash.

### Cookie de sessão

| Propriedade | Valor |
|---|---|
| `app.security.cookie.name` | `access_token` |
| `app.security.cookie.secure` | `true` |
| `app.security.cookie.http-only` | `true` |
| `app.security.cookie.same-site` | `Strict` |
| `app.security.cookie.path` | `/` |

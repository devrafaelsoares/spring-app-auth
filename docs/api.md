# Referência da API

Base: `/api/v1`. Corpo das requisições e respostas em JSON (`Content-Type: application/json`).

## Convenções

### Envelope de sucesso

```json
{
  "timestamp": "2026-12-13T15:18:29",
  "data": { },
  "message": "Autenticação realizada com sucesso.",
  "status": 200
}
```

`data` e `message` podem vir `null` quando não se aplicam.

### Envelope de erro

```json
{
  "status": 422,
  "error": "Unprocessable Entity",
  "message": "Ocorreu um erro de validação",
  "path": "/api/v1/auth/register",
  "timestamp": "2026-12-13T15:18:29",
  "errors": {
    "email": "Formato de e-mail inválido"
  }
}
```

`errors` só aparece em erros de validação. Stack traces nunca são expostos.

### Autenticação por cookies

A sessão trafega em cookies `HttpOnly`, `Secure` e `SameSite=Strict`. O cliente não lê nem envia tokens manualmente: basta enviar os cookies que a API definiu.

| Cookie | Path | Duração | Conteúdo |
|---|---|---|---|
| `access_token` | `/` | 15 min (`JWT_EXPIRATION`) | JWT RS256 com `jti` |
| `refresh_token` | `/api/v1/auth` | 7 dias (`JWT_REFRESH_EXPIRATION`) | Token opaco, de uso único |
| `device_id` | `/` | 1 ano | Identificador aleatório do dispositivo, usado pelo motor de risco |

Quando o access token vence, chame `POST /auth/refresh` para obter um novo par.

### Códigos de status

| Status | Quando |
|---|---|
| `400` | Corpo ausente ou malformado; token de confirmação inválido ou vencido |
| `401` | Não autenticado, credenciais inválidas, sessão expirada ou login negado pelo motor de risco |
| `403` | Conta não confirmada ou sem o privilégio necessário |
| `404` | Usuário ou papel não encontrado, por exemplo uma sessão de um usuário que foi removido |
| `409` | Username ou e-mail já em uso |
| `422` | Erro de validação |
| `429` | Excesso de falhas vindas da mesma rede, ou de códigos pedidos para a mesma conta |
| `500` | Erro inesperado. A resposta traz uma mensagem genérica, sem detalhes internos |

---

## Autenticação

### `POST /auth/register`

Cria a conta desativada e envia o link de confirmação por e-mail.

```json
{
  "name": "Ana Souza",
  "username": "ana",
  "email": "ana@example.com",
  "password": "senha-forte-123"
}
```

`201 Created`

```json
{
  "timestamp": "2026-12-13T15:18:29",
  "data": {
    "id": "8f1c2a4e-5b6d-4c3e-9f7a-1b2c3d4e5f60",
    "email": "ana@example.com",
    "status": "Verificação de conta pendente. Acesse seu email."
  },
  "message": "Usuário registrado com sucesso.",
  "status": 201
}
```

Erros: `409` (username ou e-mail em uso), `422` (validação).

### `GET /auth/confirm?token={uuid}`

Ativa a conta. O token vale 24 horas (`CONFIRMATION_TOKEN_TTL`) e é de uso único.

`200 OK` com `message: "Conta ativada com sucesso."`

Erros: `400` (token inválido, já usado ou vencido).

### `POST /auth/confirm/resend`

Gera um novo link e o envia, se o e-mail pertence a uma conta ainda não confirmada.

```json
{ "email": "ana@example.com" }
```

`202 Accepted`, sempre com a mesma mensagem, exista o e-mail ou não. Pedidos repetidos dentro de `CONFIRMATION_RESEND_INTERVAL` (1 minuto) são ignorados.

### `POST /auth/login`

```json
{
  "username": "ana",
  "password": "senha-forte-123"
}
```

A senha é verificada e, em seguida, o [motor de risco](risk-based-authentication.md) decide o resultado.

**`200 OK`: acesso liberado.** Define `access_token`, `refresh_token` e, para um dispositivo novo, `device_id`. Logins de risco moderado também recebem um e-mail de "novo acesso".

```json
{
  "timestamp": "2026-12-13T15:18:29",
  "data": {
    "user": {
      "name": "Ana Souza",
      "username": "ana",
      "email": "ana@example.com",
      "enabled": true,
      "roles": ["USER"],
      "privileges": ["user:read"]
    },
    "expires_in": 900
  },
  "message": "Autenticação realizada com sucesso.",
  "status": 200
}
```

**`202 Accepted`: código necessário.** Um código de 6 dígitos foi enviado ao e-mail da conta. Conclua com `POST /auth/login/verify`.

```json
{
  "timestamp": "2026-12-13T15:18:29",
  "data": { "challenge_id": "3d6f0a8e-2c1b-4e5f-8a7d-9b0c1d2e3f40" },
  "message": "Acesso fora do seu padrão habitual. Enviamos um código para o seu e-mail.",
  "status": 202
}
```

Erros:

| Status | Motivo |
|---|---|
| `401` | Credenciais inválidas. A resposta é a mesma quando o motor de risco nega o acesso, para que um atacante não descubra que acertou a senha; o dono recebe um alerta por e-mail |
| `403` | Conta não confirmada |
| `429` | Rede com excesso de falhas, ou mais de 3 códigos pedidos para a conta em 15 minutos |

### `POST /auth/login/verify`

```json
{
  "challenge_id": "3d6f0a8e-2c1b-4e5f-8a7d-9b0c1d2e3f40",
  "code": "482913"
}
```

`200 OK` com o mesmo corpo e os mesmos cookies do login liberado. O dispositivo passa a ser conhecido e os próximos logins dele tendem a entrar direto.

Erros: `401` (código inválido ou vencido). O código vale 10 minutos e o desafio é descartado após 5 tentativas erradas.

### `POST /auth/refresh`

Usa o cookie `refresh_token`; não tem corpo. Devolve um novo `access_token` e um novo `refresh_token`. O anterior deixa de valer.

`200 OK` com o mesmo corpo do login e `message: "Sessão renovada com sucesso."`

Erros: `401` (refresh token ausente, já usado, vencido ou revogado; conta desativada).

### `POST /auth/logout`

Revoga o access token e o refresh token da requisição e remove os dois cookies. Responde `200 OK` mesmo sem sessão ativa.

---

## Usuários

### `GET /users/me`

Requer sessão. Retorna o usuário autenticado.

`200 OK`

```json
{
  "timestamp": "2026-12-13T15:18:29",
  "data": {
    "name": "Ana Souza",
    "username": "ana",
    "email": "ana@example.com",
    "enabled": true,
    "roles": ["USER"],
    "privileges": ["user:read"]
  },
  "message": null,
  "status": 200
}
```

Erros: `401` (sem sessão, token adulterado, vencido ou revogado, conta desativada).

---

## Auditoria

### `GET /audit/login-attempts?page=0&size=20`

Requer o privilégio `audit:log:read` (papéis `SUPPORT` e `SUPER_ADMIN`). Lista os eventos de login, do mais recente para o mais antigo. `size` vai de 1 a 100.

`200 OK`

```json
{
  "timestamp": "2026-12-13T15:18:29",
  "data": [
    {
      "username": "ana",
      "ip": "200.10.20.30",
      "browser": "Firefox",
      "os": "Windows",
      "score": 25,
      "reasons": "dispositivo novo (+20); navegador novo (+15); rede habitual (-10)",
      "outcome": "NOTIFIED",
      "createdAt": "2026-12-13T15:18:29"
    }
  ],
  "message": null,
  "status": 200
}
```

| `outcome` | Significado |
|---|---|
| `REGISTERED` | Contexto do cadastro, usado como linha de base |
| `ALLOWED` | Login liberado |
| `NOTIFIED` | Login liberado com e-mail de novo acesso |
| `CHALLENGED` | Código enviado por e-mail |
| `CHALLENGE_PASSED` | Código confirmado |
| `DENIED` | Login negado pelo motor de risco |

Erros: `401` (sem sessão), `403` (sem o privilégio).

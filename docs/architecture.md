# Arquitetura

A API é uma aplicação Spring Boot sem estado de sessão no servidor (`SessionCreationPolicy.STATELESS`). Ela guarda o que é permanente no PostgreSQL, o que é volátil e tem prazo no Redis, e manda e-mails por SMTP. No ambiente de desenvolvimento, o Compose sobe a aplicação, o PostgreSQL e o Redis; o servidor SMTP é externo.

## Componentes

```mermaid
flowchart LR
    C[Cliente HTTP]

    subgraph compose[docker compose]
        A[API<br/>Spring Boot 4.2 · Java 21]
        P[(PostgreSQL 16)]
        R[(Redis 7)]
    end

    S[Servidor SMTP]

    C -- "JSON + cookies" --> A
    A -- "usuários, papéis, histórico de logins" --> P
    A -- "contadores, códigos, refresh tokens, tokens revogados" --> R
    A -- "confirmação, códigos, alertas" --> S
```

| Componente | Responsabilidade | Se ficar indisponível |
|---|---|---|
| API | Endpoints REST, motor de risco, emissão e validação de tokens | |
| PostgreSQL | Usuários, papéis, privilégios, confirmações e histórico de logins | Cadastro, login e qualquer endpoint que leia usuários falham |
| Redis | Contadores de falha, códigos de verificação, refresh tokens e tokens revogados | Os contadores são lidos como zero e o login segue com os outros sinais, mas não emite sessão, porque refresh tokens e códigos dependem do Redis |
| SMTP | Links de confirmação, códigos de verificação, avisos de novo acesso e alertas | A falha é registrada no log e a requisição segue; o usuário não recebe o e-mail |

## Organização do código

Pacotes em `src/main/java/br/devrafaelsoares/SpringBootAuth`:

| Pacote | Responsabilidade |
|---|---|
| `controllers` | Endpoints REST: autenticação, usuário autenticado e auditoria |
| `security` | Contexto do cliente (`ClientContextResolver`), contadores (`LoginVelocity`), motor de risco (`RiskEngine`), código por e-mail (`StepUpChallenges`) e armazenamento de tokens (`TokenStore`) |
| `config` | Cadeia de filtros do Spring Security, filtro JWT, encoder Argon2 e propriedades tipadas |
| `services` | Regras de negócio: usuários, papéis, confirmação, JWT, cookies e e-mail. Interfaces no pacote e implementações em `services.impl` |
| `domain` | Entidades JPA e enums de papéis e privilégios |
| `repositories` | Acesso a dados com Spring Data JPA |
| `dtos` | Contratos de entrada e saída da API |
| `exceptions` | Exceções de domínio e tratamento global de erros (`GlobalExceptionHandler`) |
| `seeders` | Criação dos papéis, privilégios e do administrador inicial na inicialização |
| `common` | Mensagens exibidas ao usuário (`SystemMessages`) |

O fluxo de uma requisição segue controllers → services → repositories. O `JwtAuthenticationFilter` valida o cookie `access_token` antes de qualquer controller.

## Modelo de dados

Derivado das entidades em `domain/user`. As tabelas são criadas pelo Hibernate (`ddl-auto: update`), sem migrações.

```mermaid
erDiagram
    users ||--o{ user_roles : ""
    roles ||--o{ user_roles : ""
    roles ||--o{ roles_privileges : ""
    privileges ||--o{ roles_privileges : ""
    users ||--o| users_confirmation : "confirma"
    users ||--o{ login_attempts : "registra"

    users {
        UUID id PK
        string name
        string username
        string email
        string password
        boolean is_enabled
    }
    roles {
        UUID id PK
        string name
        string description
    }
    privileges {
        UUID id PK
        string name
        string description
    }
    user_roles {
        UUID user_id FK
        UUID role_id FK
    }
    roles_privileges {
        UUID role_id FK
        UUID privilege_id FK
    }
    users_confirmation {
        UUID id PK
        UUID token
        datetime created_date
        UUID user_id FK
    }
    login_attempts {
        UUID id PK
        UUID user_id FK
        string ip
        string network
        string browser
        string os
        int score
        string reasons
        string outcome "REGISTERED, ALLOWED, NOTIFIED, CHALLENGED, CHALLENGE_PASSED, DENIED"
        boolean trusted
        datetime created_at
    }
```

Contadores de falha, códigos de verificação, refresh tokens e tokens revogados ficam no Redis, fora deste modelo.

### Papéis e privilégios

Os papéis e seus privilégios são criados pelo `RoleSeeder` a cada inicialização, se ainda não existirem.

| Papel | Privilégios |
|---|---|
| `USER` | `user:read` |
| `SUPPORT` | `user:read`, `billing:read`, `audit:log:read` |
| `MANAGER` | `user:read`, `user:create`, `user:update`, `billing:read` |
| `ADMIN` | `user:read`, `user:create`, `user:update`, `billing:read`, `billing:write` |
| `SUPER_ADMIN` | Todos, incluindo `user:delete`, `system:settings:read` e `system:settings:write` |

No Spring Security, cada papel vira a authority `ROLE_<PAPEL>` e cada privilégio vira uma authority com o nome em maiúsculas (`AUDIT:LOG:READ`).

# Contribuindo

Obrigado pelo interesse em contribuir. Este guia explica como preparar o ambiente, o que se espera de um pull request e como o código é organizado.

## Antes de começar

- Para mudanças grandes ou de comportamento, abra uma issue antes e descreva o problema e a proposta. Assim a discussão acontece antes do código.
- Para vulnerabilidades, não abra issue: siga a [política de segurança](SECURITY.md).

## Ambiente

Requisitos: Docker com Compose v2. Para rodar fora do container, também Java 21.

```bash
cp .env.example .env
docker compose up -d
```

O Compose sobe a aplicação, o PostgreSQL e o Redis. O código fica montado no container e é recompilado ao salvar.

## Testes

```bash
./gradlew test
```

Ou, dentro do container:

```bash
docker exec spring-auth-app ./gradlew test --no-daemon
```

O teste de fluxo completo usa Testcontainers e precisa de Docker; sem ele, é pulado. O CI roda a suíte inteira em todo pull request.

Toda mudança de comportamento vem com teste. Para lógica de segurança, prefira testes de cenário que descrevam o caso em linguagem de negócio, como os de `RiskEngineTest`.

## Fluxo de trabalho

1. Crie um branch a partir da `main`: `feat/…`, `fix/…`, `docs/…`.
2. Faça commits pequenos e coesos.
3. Garanta que `./gradlew build` passa.
4. Abra o pull request descrevendo o problema, a solução e como testar.

## Mensagens de commit

O projeto segue o [Conventional Commits](https://www.conventionalcommits.org/pt-br/).

| Tipo | Uso |
|---|---|
| `feat` | Nova funcionalidade |
| `fix` | Correção de bug |
| `docs` | Documentação |
| `test` | Testes |
| `refactor` | Mudança de código sem mudar comportamento |
| `build` | Build e dependências |
| `ci` | Integração contínua |
| `chore` | Manutenção |

Exemplo: `fix(auth): reject revoked tokens in the JWT filter`.

## Convenções de código

- Mantenha a separação em camadas: controllers → services → repositories. Serviços expõem uma interface e uma implementação em `services.impl`.
- Mensagens exibidas ao usuário ficam em `SystemMessages`.
- Valores ajustáveis vão para o `.env`, com padrão no `application.yml`, e não para constantes no código.
- Respostas de erro passam pelo `GlobalExceptionHandler`. Nunca exponha stack traces ou detalhes internos.
- Em fluxos de autenticação, não revele se um usuário ou e-mail existe.

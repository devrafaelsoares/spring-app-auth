# Autenticação baseada em risco

Uma senha certa prova pouco: senhas vazadas são reutilizadas em massa (credential stuffing), e botnets espalham as tentativas por milhares de IPs para não esbarrar em limites por IP. Por isso, cada login com senha válida recebe um score calculado a partir do contexto em que acontece, e é esse score que decide o resultado.

O desenho segue um princípio: **errar contra o atacante, nunca contra o dono da conta**. Nenhum sinal bloqueia sozinho. Um contexto estranho, mas humano, leva no máximo a um código por e-mail.

## Fluxo

1. **Contexto.** A requisição vira um conjunto de sinais sobre o cliente (veja [Sinais do cliente](#sinais-do-cliente)).
2. **Barreira de rede.** Se a rede do cliente acumulou falhas demais na janela, a requisição recebe `429` antes da verificação de senha. Isso poupa CPU e memória do Argon2 e corta ataques concentrados. Quem apresenta um dispositivo já validado passa.
3. **Senha.** Verificada com Argon2. Username inexistente também passa pelo Argon2, para que o tempo de resposta não revele quais contas existem. Falhas alimentam os contadores.
4. **Score.** Os sinais do cliente são comparados com o histórico do usuário e com os contadores, e os pesos são somados. O score mínimo é 0.
5. **Decisão.** O score cai em uma das faixas abaixo, e o evento é registrado no histórico.

## Decisões

| Score | Decisão | O que acontece |
|---|---|---|
| abaixo de 25 | `ALLOW` | Entra |
| 25 a 59 | `ALLOW_NOTIFY` | Entra, e o dono recebe um e-mail de novo acesso |
| 60 a 84 | `STEP_UP` | Recebe um código de 6 dígitos por e-mail e conclui o login com ele |
| 85 ou mais | `DENY` | Resposta igual à de senha errada; o dono recebe um alerta de que a senha correta foi usada |

Após um código confirmado, o dispositivo passa a ser conhecido. Quem trocou de navegador passa pelo código uma vez, e depois volta a entrar direto.

## Sinais do cliente

Tudo o que o cliente envia pode ser falsificado. O motor não tenta descobrir a informação "verdadeira": ele usa sinais caros de forjar e trata incoerências como evidência.

| Sinal | Como é obtido |
|---|---|
| IP | `remoteAddr` da conexão. O `X-Forwarded-For` só é considerado quando a conexão vem de um proxy listado em `RISK_TRUSTED_PROXIES`; nesse caso vale o primeiro IP da direita que não é proxy |
| Rede | Prefixo /24 (IPv4) ou /64 (IPv6) do IP. Agrupa NATs, operadoras e faixas de botnet |
| Navegador e sistema | Extraídos do User-Agent pelas listas `browsers.txt` e `operating-systems.txt` |
| Automação | User-Agent vazio ou com um trecho de `automation-agents.txt` (curl, python, headless, selenium…) |
| Incoerência | O User-Agent diz ser um navegador, mas faltam headers que esse navegador sempre envia, segundo `required-headers.txt` (por exemplo, Chrome sem `Sec-CH-UA`) |
| Fingerprint de software | Hash do conjunto e da ordem dos headers, do User-Agent e do `Accept-Language`. Identifica o software, não a pessoa |
| Dispositivo | Cookie `device_id`: um valor aleatório emitido pelo servidor após um login aceito. É o sinal mais forte, porque não pode ser forjado, só roubado |

## Histórico do usuário

O cadastro e cada login aceito ficam registrados com o contexto em que aconteceram. Esse histórico define o que é "normal" para cada usuário:

- dispositivos já validados;
- navegadores e sistemas já usados;
- redes de onde ele costuma entrar;
- o contexto do cadastro, que serve de linha de base para o primeiro login.

O histórico é apagado após `RISK_RETENTION_DAYS` (90 dias). Por consequência, um dispositivo sem uso há mais tempo que isso volta a ser tratado como novo.

## Pesos

| Sinal | Peso padrão |
|---|---|
| Dispositivo conhecido | −40 |
| Dispositivo novo | +20 |
| Primeiro login no mesmo contexto do cadastro | −30 |
| Navegador e sistema habituais | −15 |
| Navegador novo | +15 |
| Sistema operacional novo | +10 |
| Rede habitual | −10 |
| Rede nova | +15 |
| Cliente automatizado | +30 |
| Headers incoerentes com o navegador declarado | +20 |
| Falhas recentes na conta (≥ 5 na janela) | +20 |
| Conta sob ataque (≥ 20 na janela) | +35 |
| Rede testando várias contas (≥ 5) | +30 |
| Mesmo software testando várias contas (≥ 20) | +15 |
| Ataque em andamento no sistema (só sem dispositivo conhecido) | +25 |

Todos os pesos e limites são ajustáveis pelo `.env`. Veja [Configuração](configuration.md#autenticação-baseada-em-risco).

### Cenários de referência

Estes cenários fazem parte da suíte de testes (`RiskEngineTest`):

| Cenário | Score | Decisão |
|---|---|---|
| Primeiro login, no mesmo navegador e rede do cadastro | 0 | Entra |
| Dispositivo conhecido | 0 | Entra |
| Troca de navegador na mesma rede | 25 | Entra com aviso |
| Navegador, sistema e rede novos | 60 | Código por e-mail |
| Script com a senha certa, de rede nova | 90 | Negado |
| Dono com dispositivo conhecido, conta sob ataque distribuído | 0 | Entra |

## Contadores contra botnets

Um limite por IP não segura uma botnet: cada IP tenta uma ou duas vezes. Por isso as falhas são contadas no Redis em várias dimensões ao mesmo tempo, dentro de uma janela de `RISK_WINDOW` (15 minutos):

| Contador | O que detecta |
|---|---|
| Falhas por conta, de qualquer IP | Ataque distribuído contra uma conta específica |
| Falhas por rede | Ataque concentrado em uma faixa de IPs |
| Contas distintas com falha por rede | Uma rede testando muitas contas |
| Contas distintas com falha por fingerprint | O mesmo software testando muitas contas a partir de IPs diferentes |
| Proporção global de falhas | Ataque em andamento no sistema como um todo |

As contas nunca são bloqueadas por excesso de falhas: isso daria ao atacante uma forma fácil de impedir o dono de entrar. As falhas aumentam o score, e o dono com dispositivo conhecido não é afetado.

Se o Redis estiver indisponível, os contadores são lidos como zero e o login segue com os demais sinais.

## Código por e-mail

- 6 dígitos, válido por `RISK_STEP_UP_CODE_TTL` (10 minutos). Só o hash do código é armazenado.
- O desafio é descartado após `RISK_STEP_UP_MAX_ATTEMPTS` (5) tentativas erradas.
- Cada conta recebe no máximo `RISK_STEP_UP_MAX_CHALLENGES` (3) códigos por janela. Isso impede que quem tem a senha inunde a caixa do dono ou multiplique as tentativas de adivinhar o código.

## Listas

Os arquivos ficam em `src/main/resources/security/` e podem ser substituídos pelas variáveis `RISK_LIST_*`, que aceitam `classpath:` ou `file:`.

| Arquivo | Formato | Observação |
|---|---|---|
| `browsers.txt` | `trecho do User-Agent=nome` | A primeira linha que casar vence, então a ordem importa: Edge e Opera antes de Chrome, Chrome antes de Safari |
| `operating-systems.txt` | `trecho do User-Agent=nome` | Android antes de Linux, iOS antes de macOS |
| `automation-agents.txt` | um trecho por linha | Comparação sem diferenciar maiúsculas |
| `ignored-headers.txt` | um header por linha | Headers que mudam a cada requisição e ficam fora do fingerprint |
| `required-headers.txt` | `trecho do User-Agent=header` | `*` vale para qualquer User-Agent reconhecido como navegador |

## Calibração

1. Suba com `RISK_ENFORCE=false`. No modo sombra, o score e os motivos são calculados e registrados, mas todo login com senha certa entra.
2. Acompanhe as decisões em `GET /api/v1/audit/login-attempts`, que traz o score e o peso de cada motivo.
3. Ajuste pesos e faixas no `.env` até que logins legítimos fiquem abaixo de `RISK_THRESHOLD_STEP_UP`.
4. Volte para `RISK_ENFORCE=true`.

## Implantação atrás de proxy

Atrás de um proxy reverso ou balanceador, todas as conexões chegam com o IP do proxy. Sem `RISK_TRUSTED_PROXIES`, todos os usuários parecem vir da mesma rede, e a barreira de rede pode barrar todo mundo durante um ataque. Liste nessa variável os IPs dos seus proxies.

## Limitações conhecidas

- Client Hints (`Sec-CH-UA`) só são enviados em HTTPS ou `localhost`. Servido por HTTP puro, todo Chrome legítimo seria marcado como incoerente.
- Ferramentas como Insomnia e Postman contam como automação.
- Os contadores usam janela fixa, não deslizante.
- Os limites do modo ataque são fixos; ainda não se adaptam ao tráfego normal do sistema.
- Não há geolocalização de IP, então os sinais de país novo e de viagem impossível não existem.

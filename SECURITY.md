# Política de segurança

## Versões suportadas

Apenas a versão mais recente da branch `main` recebe correções de segurança.

## Como reportar uma vulnerabilidade

**Não abra uma issue pública.** Use o reporte privado do GitHub:

1. Acesse a aba **Security** do repositório.
2. Clique em **Report a vulnerability**.
3. Descreva o problema, os passos para reproduzir, o impacto esperado e, se possível, uma sugestão de correção.

O recebimento é confirmado em até 5 dias úteis. Depois da análise, você recebe uma avaliação e, se a falha for confirmada, uma previsão de correção. O crédito pela descoberta é dado no aviso de segurança, se você quiser.

## Escopo

Interessam especialmente falhas que permitam:

- entrar em uma conta sem a senha ou sem o código de verificação;
- reutilizar ou forjar access tokens, refresh tokens ou cookies de dispositivo;
- contornar o motor de risco ou os contadores contra força bruta;
- descobrir quais usuários ou e-mails estão cadastrados;
- acessar dados ou endpoints sem o privilégio necessário.

## Fora do escopo

- As chaves RSA, a senha padrão do banco em `application-dev.yml` e as credenciais de exemplo do repositório: são de desenvolvimento e documentadas como tal.
- Negação de serviço por volume de tráfego.
- Ataques que exigem acesso físico ou o dispositivo da vítima já comprometido.

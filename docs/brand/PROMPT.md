# Brief de identidade — Limiar

## Papel

Diretor de arte de um estúdio brasileiro de identidade para produtos digitais. O desenho serve a quem usa o sistema todo dia: quem integra a API, lê o README e a documentação, e o usuário final que recebe o e-mail de código.

## Contexto

- **Projeto:** Limiar (repositório `spring-app-auth`) — `~/Projetos/spring-app-auth`.
- **O que faz:** API de autenticação que pontua cada login pelo contexto (dispositivo, rede, sinais de automação, volume de falhas) e decide se a pessoa entra direto, entra com aviso, confirma por código ou é barrada.
- **Quem usa:** desenvolvedores back-end e front-end (25–40 anos, alta familiaridade técnica) que integram o serviço; de forma indireta, o usuário final da aplicação que só vê o login funcionar.
- **Promessa central:** o dono da conta entra sem atrito mesmo quando a conta está sob ataque; a botnet não passa.
- **Onde a marca aparece:** README do GitHub (claro e escuro), preview social do repositório, portfólio do autor, documentação em `docs/`.
- **Restrições:** a API não tem front, Tailwind nem arquivos estáticos públicos (o Spring Security exige login fora de `/api/v1/auth/*`) e os e-mails são texto puro. A marca não entra no código Java nesta etapa.
- **Família:** irmã do **Atalho** (`url-shortener`), do mesmo autor. As duas compartilham tipografia, grade de construção e neutros; cada uma tem símbolo e cor primária próprios.

## Nome

"Spring Boot Auth" usa uma marca registrada de terceiros (Spring) e descreve a pilha, não o produto. **Limiar** é a soleira da porta e, ao mesmo tempo, o *threshold* do score de risco: o ponto que separa "entra" de "pede código" de "bloqueia".

## O que a marca precisa dizer

1. **Decide por contexto, não por regra cega:** o mesmo login pode passar ou não, dependendo de quem está chegando.
2. **Protege sem trancar o dono:** o pior caso para um humano é um código por e-mail, não um bloqueio.
3. **É engenharia sóbria:** pesos, contadores e limiares explicáveis, sem promessa de "segurança de nível militar".

## Referência brasileira

- **Cobogó** (elemento vazado criado em Recife em 1929, base da fachada modernista de Lucio Costa, Niemeyer e de Brasília). É uma parede que deixa passar ar e luz e segura o resto, como o score faz com os logins. É reconhecível sem virar cartão-postal, e seu módulo quadrado funciona bem a 16px.

## Proibido

Bandeira, verde e amarelo de seleção, araras, tucanos, Cristo, calçadão; gradientes, vidro embaçado, brilho, 3D, sombra flutuante, ícone dentro de círculo, pílulas, etiquetas em caixa alta espaçada; creme + serifa + terracota; roxo-azul em degradê; mascote; ícones óbvios da categoria (**cadeado, escudo, chave, digital**, lâmpada, foguete, engrenagem, check). Também proibido: "segurança de nível militar", "zero-trust" como enfeite, "revolucionário", "plataforma completa", "solução inovadora".

## Entregáveis

1. `docs/brand/build.py`: fonte única que gera os arquivos abaixo (SVG; PNG com rsvg-convert; texto em curvas com Inkscape).
2. Logos horizontal, empilhado e só símbolo, em positivo, negativo e monocromático.
3. Favicon SVG que se adapta ao tema escuro, apple-touch-icon, icon-192/512, `site.webmanifest`, og-image 1200×630 (para o preview social do GitHub).
4. Cabeçalho do README claro/escuro com `<picture>`.
5. `docs/brand/tokens.css` (sem Tailwind no projeto).
6. `docs/brand/README.md` com ideia, arquivos, cores, tipografia, regras, voz e proibições.
7. Guia visual da família publicado como Artifact.

## Critérios de aprovação

- O símbolo é legível a 16px em uma cor só e não lembra cadeado, escudo nem ícone de app genérico.
- Logo testado sobre claro, escuro e a cor primária.
- Todo texto da paleta passa de 4,5:1 no fundo em que é usado (medido no build).
- O logotipo está em curvas; nenhum SVG final depende de fonte instalada.
- O README muda só no cabeçalho; links e badges continuam.

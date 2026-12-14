# Identidade visual — Limiar

![Símbolo e logo sobre claro, escuro e Azulejo](preview.png)

> **Autenticação adaptativa por risco para Spring Boot**

## A ideia

O cobogó é a parede vazada do modernismo brasileiro: deixa passar ar e luz e segura o resto. O símbolo é um módulo de cobogó com três vãos fechados e um quarto aberto até o chão, que é a passagem. É o que o Limiar faz com cada login: filtra pelo contexto e abre a porta para quem é dono.

**Limiar** é a soleira da porta e também o limite do score de risco: o ponto que separa "entra" de "pede código" de "barra". Substitui "Spring Boot Auth", que usava uma marca de terceiros e descrevia a pilha, não o produto. O repositório continua `spring-app-auth`.

O Limiar faz parte de uma família com o Atalho (`url-shortener`): mesma tipografia, mesma grade de 24 unidades e mesmos neutros. Cada um tem seu símbolo e sua cor primária.

## Arquivos

Tudo sai de `build.py`. Para regenerar (precisa de `inkscape`, `rsvg-convert` e das fontes IBM Plex Sans e Plex Mono instaladas):

```bash
python3 docs/brand/build.py
```

| Arquivo | Uso |
|---|---|
| `logo/limiar-horizontal-{positivo,negativo,mono}.svg/.png` | Logo principal. Positivo sobre claro, negativo sobre escuro, mono para uma cor só |
| `logo/limiar-empilhado-*.svg/.png` | Espaços quadrados: avatar do GitHub, slides, impressos |
| `logo/limiar-simbolo-*.svg/.png` | Só o símbolo, a partir de 16px |
| `web/favicon.svg` | Favicon que troca de cor com o tema escuro do sistema |
| `web/favicon-32.png`, `apple-touch-icon.png`, `icon-192.png`, `icon-512.png`, `site.webmanifest` | Ícones e manifesto para quando houver front |
| `social/og-image.png` | 1200×630. Subir em *Settings → Social preview* do repositório |
| `readme/header-{claro,escuro}.svg` | Cabeçalho do README com `<picture>` |
| `tokens.css` | Cores, fontes, raio e movimento em variáveis CSS com prefixo `--limiar-` |
| `PROMPT.md` | Brief que originou a marca |

Os SVG têm texto em curvas e não dependem de fonte instalada.

## Cores

Contraste medido pelo `build.py`; o build falha se algum par usado como texto ficar abaixo de 4,5:1.

| Cor | Hex | Token | Papel | Contraste |
|---|---|---|---|---|
| **Asfalto** | `#17191C` | `--limiar-asfalto` | Texto principal e fundo escuro | 15.98:1 sobre Caiado; 8.39:1 sobre Louça |
| **Concreto** | `#5B616A` | `--limiar-concreto` | Texto secundário, legendas, fios | 5.67:1 sobre Caiado |
| **Caiado** | `#F4F4F1` | `--limiar-caiado` | Fundo claro e texto sobre escuro | 7.21:1 sobre Azulejo; 15.98:1 sobre Asfalto |
| **Azulejo** | `#1F4E9E` | `--limiar-azulejo` | Cor primária: símbolo, links, ação principal | 7.21:1 sobre Caiado |
| **Louça** | `#93B4EE` | `--limiar-louca` | Primária no tema escuro: símbolo e links sobre Asfalto | 8.39:1 sobre Asfalto |
| **Urucum** | `#B3410E` | `--limiar-urucum` | Login barrado e erros, só sobre fundo claro | 5.18:1 sobre Caiado |

Urucum serve para erro e acesso negado **só sobre fundo claro**. No tema escuro, o erro é texto Caiado com um marcador Urucum ao lado.

## Tipografia

**IBM Plex Sans** no logotipo e nos textos; **IBM Plex Mono** em código, URLs e tokens. A escolha é funcional: a Plex foi desenhada para contextos de engenharia e diferencia `I`, `l` e `1` e `0` e `O`, o que importa em códigos curtos, tokens e e-mails mascarados. O logotipo usa Plex Sans SemiBold em minúsculas; as legendas usam Regular.

## Regras de uso

- **Respiro mínimo:** metade da altura do símbolo em volta do logo.
- **Tamanho mínimo:** símbolo a 16px; logo horizontal a 96px de largura. Abaixo disso, use só o símbolo.
- **Proporção:** no horizontal, o símbolo tem a altura das ascendentes do texto e o vão entre eles é 0,42 do símbolo. Não redimensione as partes separadamente.
- **Fundo:** positivo sobre Caiado ou branco; negativo sobre Asfalto ou preto; sobre Azulejo, use o mono em Caiado.
- **Cantos:** 2px no máximo em botões e campos. Sem pílulas.
- **Movimento:** 160ms com `cubic-bezier(.23, 1, .32, 1)`, só `transform` e `opacity`; `scale(.97)` ao pressionar; nada com `prefers-reduced-motion`.

## Voz

Frases curtas, verbo no começo, o fato antes do adjetivo. Diz o que aconteceu e o que a pessoa faz agora.

- **Certo:** "Não reconhecemos este dispositivo. Enviamos um código de 6 dígitos para r\*\*\*@gmail.com."
- **Errado:** "Acesso bloqueado por segurança de nível militar! 🔒"

## Proibido

- Distorcer, girar, contornar ou pôr sombra no logo; trocar a fonte do logotipo; recolorir fora da paleta.
- Pôr o símbolo dentro de círculo ou pílula.
- Gradientes, vidro embaçado, brilho, 3D, sombra flutuante, etiquetas em caixa alta espaçada.
- Bandeira, verde e amarelo de seleção, araras, tucanos, Cristo, calçadão, mascote.
- Ícones óbvios da categoria (cadeado, escudo, chave, corrente, foguete, raio, check).
- "Revolucionário", "plataforma completa", "solução inovadora", "nível militar", "enterprise" como adjetivo.

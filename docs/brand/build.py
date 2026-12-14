#!/usr/bin/env python3
"""Fonte única da identidade visual. Gera SVG, PNG, ícones, og-image e tokens.

Uso: python3 docs/brand/build.py   (precisa de inkscape, rsvg-convert e IBM Plex Sans/Mono)
Os textos viram curvas com o Inkscape, então os SVG finais não dependem de fonte instalada.
"""
import base64, json, math, os, re, subprocess, sys, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))

# ─────────────────────────── configuração da marca ───────────────────────────
# BRAND-CONFIG-START
BRAND = {
    "slug": "limiar",
    "name": "Limiar",
    "word": "limiar",
    "tagline": "Autenticação adaptativa por risco para Spring Boot",
    "descricao": "API de autenticação adaptativa: pontua cada login pelo contexto e decide entre acesso direto, verificação por código ou bloqueio.",
    "repo": "github.com/devrafaelsoares/spring-app-auth",
    # Cobogó com três vãos e um quarto aberto até o chão: a passagem.
    "symbol": ("M0 0H24V24H20V14H14V24H0Z "
               "M4 4H10V10H4Z M14 4H20V10H14Z M4 14H10V20H4Z"),
    "primary": "azulejo",
    "primary_light": "louca",
    "colors": [
        ("asfalto", "Asfalto", "#17191C", "Texto principal e fundo escuro"),
        ("concreto", "Concreto", "#5B616A", "Texto secundário, legendas, fios"),
        ("caiado", "Caiado", "#F4F4F1", "Fundo claro e texto sobre escuro"),
        ("azulejo", "Azulejo", "#1F4E9E", "Cor primária: símbolo, links, ação principal"),
        ("louca", "Louça", "#93B4EE", "Primária no tema escuro: símbolo e links sobre Asfalto"),
        ("urucum", "Urucum", "#B3410E", "Login barrado e erros, só sobre fundo claro"),
    ],
}
# BRAND-CONFIG-END

FONT = "IBM Plex Sans"
MONO = "IBM Plex Mono"
C = {k: hexv for k, _, hexv, _ in BRAND["colors"]}
PRI, PRI_L = C[BRAND["primary"]], C[BRAND["primary_light"]]
INK, MID, PAPER = C["asfalto"], C["concreto"], C["caiado"]

OUT = {d: os.path.join(HERE, d) for d in ("logo", "web", "readme", "social")}
for d in OUT.values():
    os.makedirs(d, exist_ok=True)


# ─────────────────────────── contraste WCAG ───────────────────────────
def lum(h):
    r, g, b = (int(h[i:i + 2], 16) / 255 for i in (1, 3, 5))
    f = lambda c: c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b)


def ratio(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


PAIRS = [  # (texto, fundo) que a marca usa de fato
    ("asfalto", "caiado"), ("concreto", "caiado"), (BRAND["primary"], "caiado"),
    ("caiado", BRAND["primary"]), ("urucum", "caiado"), ("caiado", "asfalto"),
    (BRAND["primary_light"], "asfalto"), ("asfalto", BRAND["primary_light"]),
]


def check_contrast():
    rows, ok = [], True
    for fg, bg in PAIRS:
        r = ratio(C[fg], C[bg])
        ok &= r >= 4.5
        rows.append((fg, bg, r))
        print(f"  {fg:>10} sobre {bg:<10} {r:5.2f}:1 {'ok' if r >= 4.5 else 'FALHA'}")
    if not ok:
        sys.exit("contraste abaixo de 4,5:1: ajuste a paleta")
    return rows


# ─────────────────────────── texto em curvas ───────────────────────────
def text_path(text, weight=600, size=100, family=FONT):
    """Converte texto em path com o Inkscape. Devolve (d, x, top, w, h, baseline)."""
    with tempfile.TemporaryDirectory() as tmp:
        src, dst = os.path.join(tmp, "t.svg"), os.path.join(tmp, "o.svg")
        safe = text.replace("&", "&amp;").replace("<", "&lt;")
        open(src, "w").write(
            f'<svg xmlns="http://www.w3.org/2000/svg" width="4000" height="400">'
            f'<text id="t" x="0" y="300" font-family="{family}" font-weight="{weight}" '
            f'font-size="{size}">{safe}</text></svg>')
        subprocess.run(["inkscape", src, "--export-text-to-path", "--export-plain-svg",
                        f"--export-filename={dst}"], check=True, capture_output=True)
        svg = open(dst).read()
        q = subprocess.run(["inkscape", "--query-all", dst], check=True,
                           capture_output=True, text=True).stdout
    d = " ".join(re.findall(r'\sd="([^"]+)"', svg))
    line = [l for l in q.splitlines() if l.startswith("t,")][0]
    x, y, w, h = map(float, line.split(",")[1:])
    return {"d": d, "x": x, "top": y, "w": w, "h": h, "base": 300.0}


# ─────────────────────────── composição ───────────────────────────
def svg(w, h, body, bg=None, extra=""):
    rect = f'<rect width="{w}" height="{h}" fill="{bg}"/>' if bg else ""
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w:g}" height="{h:g}" '
            f'viewBox="0 0 {w:g} {h:g}" role="img" aria-label="{BRAND["name"]}">{extra}{rect}{body}</svg>\n')


def symbol(x, y, size, fill):
    k = size / 24
    return (f'<path transform="translate({x:g} {y:g}) scale({k:g})" fill="{fill}" '
            f'fill-rule="evenodd" d="{BRAND["symbol"]}"/>')


def glyphs(t, x, y_base, scale, fill):
    """Coloca o texto convertido com a linha de base em y_base e a borda esquerda em x."""
    tx = x - t["x"] * scale
    ty = y_base - t["base"] * scale
    return f'<path transform="translate({tx:g} {ty:g}) scale({scale:g})" fill="{fill}" d="{t["d"]}"/>'


WORD = None


def horizontal(sym_fill, word_fill, pad=0):
    """Logo horizontal. Símbolo da altura das ascendentes; respiro = 0,5 símbolo."""
    asc = WORD["base"] - WORD["top"]          # altura das ascendentes a 100px
    S = 48                                    # altura do símbolo em px na arte
    k = S / asc
    gap = S * 0.42
    w = pad * 2 + S + gap + WORD["w"] * k
    h = pad * 2 + S
    body = symbol(pad, pad, S, sym_fill) + glyphs(WORD, pad + S + gap, pad + S, k, word_fill)
    return w, h, body


def stacked(sym_fill, word_fill, pad=0):
    asc = WORD["base"] - WORD["top"]
    A = 36                                    # altura das ascendentes
    k = A / asc
    S = A * 2
    gap = A * 0.55
    ww = WORD["w"] * k
    w = pad * 2 + max(S, ww)
    h = pad * 2 + S + gap + A
    body = (symbol(pad + (w - 2 * pad - S) / 2, pad, S, sym_fill)
            + glyphs(WORD, pad + (w - 2 * pad - ww) / 2, pad + S + gap + A, k, word_fill))
    return w, h, body


def write(path, content):
    open(path, "w").write(content)
    return path


def png(svg_path, png_path, width=None, height=None):
    cmd = ["rsvg-convert", "-o", png_path]
    if width: cmd += ["-w", str(width)]
    if height: cmd += ["-h", str(height)]
    subprocess.run(cmd + [svg_path], check=True)
    return png_path


# ─────────────────────────── peças ───────────────────────────
def build_logos():
    variants = {"positivo": (PRI, INK), "negativo": (PRI_L, PAPER), "mono": (INK, INK)}
    files = []
    for vname, (sf, wf) in variants.items():
        for lname, fn in (("horizontal", horizontal), ("empilhado", stacked)):
            w, h, body = fn(sf, wf)
            p = write(f'{OUT["logo"]}/{BRAND["slug"]}-{lname}-{vname}.svg', svg(w, h, body))
            png(p, p[:-4] + ".png", height=int(h * 4))
            files.append(p)
        p = write(f'{OUT["logo"]}/{BRAND["slug"]}-simbolo-{vname}.svg', svg(24, 24, symbol(0, 0, 24, sf)))
        png(p, p[:-4] + ".png", width=512)
        files.append(p)
    return files


def build_web():
    # favicon que acompanha o tema do sistema
    fav = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="-2 -2 28 28">'
           f'<style>path{{fill:{PRI}}}@media (prefers-color-scheme:dark){{path{{fill:{PRI_L}}}}}</style>'
           f'<path fill-rule="evenodd" d="{BRAND["symbol"]}"/></svg>\n')
    write(f'{OUT["web"]}/favicon.svg', fav)
    # favicon.png 32px para quem não lê SVG
    f32 = write(f'{OUT["web"]}/favicon-32.svg', svg(28, 28, symbol(2, 2, 24, PRI)))
    png(f32, f'{OUT["web"]}/favicon-32.png', width=32)
    os.remove(f32)
    # ícones cheios: fundo primária, símbolo a 56% (dentro da zona segura de maskable)
    for name, size in (("apple-touch-icon", 180), ("icon-192", 192), ("icon-512", 512)):
        s = size * 0.56
        p = write(f'{OUT["web"]}/{name}.svg', svg(size, size, symbol((size - s) / 2, (size - s) / 2, s, PAPER), bg=PRI))
        png(p, p[:-4] + ".png")
        os.remove(p)
    manifest = {
        "name": BRAND["name"], "short_name": BRAND["name"], "description": BRAND["descricao"],
        "icons": [{"src": "icon-192.png", "sizes": "192x192", "type": "image/png"},
                  {"src": "icon-512.png", "sizes": "512x512", "type": "image/png", "purpose": "any maskable"}],
        "theme_color": PRI, "background_color": PAPER, "display": "standalone",
    }
    write(f'{OUT["web"]}/site.webmanifest', json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")


def build_readme(tag):
    for mode, (sf, wf, tf) in {"claro": (PRI, INK, MID), "escuro": (PRI_L, PAPER, "#A9AEB6")}.items():
        lw, lh, lbody = horizontal(sf, wf)
        W, H = 880, 150
        k = 1.1
        lx = (W - lw * k) / 2
        logo = f'<g transform="translate({lx:g} 18) scale({k:g})">{lbody}</g>'
        ts = 0.24
        tx = (W - tag["w"] * ts) / 2
        line = glyphs(tag, tx, 18 + lh * k + 44, ts, tf)
        write(f'{OUT["readme"]}/header-{mode}.svg', svg(W, H, logo + line))


def build_og(tag, url):
    W, H = 1200, 630
    lw, lh, lbody = horizontal(PRI, INK)
    k = 2.0
    logo = f'<g transform="translate(88 150) scale({k:g})">{lbody}</g>'
    ts = min(0.40, 740 / tag["w"])            # a frase termina antes do muro (x = 900)
    tl = glyphs(tag, 88, 150 + lh * k + 80, ts, INK)
    ul = glyphs(url, 88, H - 80, 0.22, MID)
    # muro de módulos encostados à direita, cortado pela borda (como uma parede vazada)
    M, P = 120, 120 * BRAND.get("wall_pitch", 1)
    wall = "".join(symbol(900 + c * P, -30 + r * P, M, PRI) for r in range(6) for c in range(3))
    clipdef = f'<defs><clipPath id="c"><rect x="900" width="300" height="{H}"/></clipPath></defs>'
    body = f'{clipdef}<g clip-path="url(#c)" opacity="0.16">{wall}</g>{logo}{tl}{ul}'
    p = write(f'{OUT["social"]}/og-image.svg', svg(W, H, body, bg=PAPER))
    png(p, f'{OUT["social"]}/og-image.png')


def mix(a, b, t):
    """Mistura duas cores hex: t=0 devolve a, t=1 devolve b."""
    ca = [int(a[i:i + 2], 16) for i in (1, 3, 5)]
    cb = [int(b[i:i + 2], 16) for i in (1, 3, 5)]
    return "#" + "".join(f"{round(x + (y - x) * t):02X}" for x, y in zip(ca, cb))


def build_portfolio(tag):
    """Card (1024×571) e capa (1200×630) do portfolio, com fundo na cor primária."""
    W, H = 1024, 571
    lw, lh, lbody = horizontal(PAPER, PAPER)
    k = 500 / lw
    logo = f'<g transform="translate({(W - lw * k) / 2:g} {(H - lh * k) / 2:g}) scale({k:g})">{lbody}</g>'
    p = write(f'{OUT["social"]}/portfolio-card.svg',
              svg(W, H, f'<title>{BRAND["name"]}</title>{logo}', bg=PRI))
    png(p, p[:-4] + ".png")

    W, H = 1200, 630
    M, P = 120, 120 * BRAND.get("wall_pitch", 1)
    wall = "".join(symbol(900 + c * P, -30 + r * P, M, mix(PRI, PAPER, 0.14)) for r in range(6) for c in range(3))
    clipdef = f'<defs><clipPath id="c"><rect x="900" width="300" height="{H}"/></clipPath></defs>'
    k = 2.0
    logo = f'<g transform="translate(88 210) scale({k:g})">{lbody}</g>'
    ts = min(0.40, 740 / tag["w"])
    tl = glyphs(tag, 88, 210 + lh * k + 80, ts, mix(PAPER, PRI, 0.18))
    body = f'<title>{BRAND["name"]}: capa do projeto</title>{clipdef}<g clip-path="url(#c)">{wall}</g>{logo}{tl}'
    p = write(f'{OUT["social"]}/portfolio-capa.svg', svg(W, H, body, bg=PRI))
    png(p, p[:-4] + ".png")


def build_tokens(rows):
    s = BRAND["slug"]
    lines = [f"/* Tokens da marca {BRAND['name']}. Gerado por docs/brand/build.py: não edite à mão. */",
             "/* Contraste medido (texto sobre fundo):"]
    lines += [f"   {fg} sobre {bg}: {r:.2f}:1" for fg, bg, r in rows]
    lines += ["*/", ":root {"]
    for key, name, hexv, role in BRAND["colors"]:
        lines.append(f"  --{s}-{key}: {hexv}; /* {name}: {role} */")
    lines += [
        f"  --{s}-fonte: \"{FONT}\", system-ui, sans-serif;",
        f"  --{s}-fonte-mono: \"{MONO}\", ui-monospace, monospace;",
        f"  --{s}-raio: 2px;",
        f"  --{s}-sai: cubic-bezier(.23, 1, .32, 1);",
        f"  --{s}-rapido: 160ms;",
        "",
        f"  --{s}-fundo: var(--{s}-caiado);",
        f"  --{s}-texto: var(--{s}-asfalto);",
        f"  --{s}-texto-2: var(--{s}-concreto);",
        f"  --{s}-primaria: var(--{s}-{BRAND['primary']});",
        f"  --{s}-sobre-primaria: var(--{s}-caiado);",
        "}",
        "@media (prefers-color-scheme: dark) {",
        "  :root {",
        f"    --{s}-fundo: var(--{s}-asfalto);",
        f"    --{s}-texto: var(--{s}-caiado);",
        f"    --{s}-texto-2: #A9AEB6;",
        f"    --{s}-primaria: var(--{s}-{BRAND['primary_light']});",
        f"    --{s}-sobre-primaria: var(--{s}-asfalto);",
        "  }",
        "}",
    ]
    write(f"{HERE}/tokens.css", "\n".join(lines) + "\n")


def build_preview():
    """Folha de conferência: símbolo a 16/32/48px e logo sobre claro, escuro e primária."""
    W, H = 1040, 420
    rows = [(PAPER, PRI, INK), (INK, PRI_L, PAPER), (PRI, PAPER, PAPER)]
    body = ""
    for i, (bg, sf, wf) in enumerate(rows):
        y = i * 140
        body += f'<rect y="{y}" width="{W}" height="140" fill="{bg}"/>'
        x = 30
        for s in (16, 32, 48):
            body += symbol(x, y + 70 - s / 2, s, sf)
            x += s + 30
        lw, lh, lb = horizontal(sf, wf)
        body += f'<g transform="translate(260 {y + 70 - lh / 2:g})">{lb}</g>'
        sw, sh, sb = stacked(sf, wf)
        k = 120 / sh
        body += f'<g transform="translate({1000 - sw * k:g} {y + 10:g}) scale({k:g})">{sb}</g>'
    p = write(f"{HERE}/preview.svg", svg(W, H, body))
    png(p, f"{HERE}/preview.png")
    os.remove(p)


def build_extra():
    """Gancho para artefatos específicos do projeto (ver BRAND-EXTRA)."""
    # BRAND-EXTRA-START
    pass
    # BRAND-EXTRA-END


if __name__ == "__main__":
    print(f"{BRAND['name']}: contraste")
    rows = check_contrast()
    WORD = text_path(BRAND["word"], 600)
    TAG = text_path(BRAND["tagline"], 400)
    URL = text_path(BRAND["repo"], 400, family=MONO)
    build_logos()
    build_web()
    build_readme(TAG)
    build_og(TAG, URL)
    build_portfolio(TAG)
    build_tokens(rows)
    build_preview()
    build_extra()
    print("ok")

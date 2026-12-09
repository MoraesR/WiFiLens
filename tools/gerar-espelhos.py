# -*- coding: utf-8 -*-
"""Converte as notas do Databook (Obsidian) em Markdown de repositorio.

Os arquivos em docs/ sao espelhos gerados: a fonte da verdade e o vault do
Obsidian. Editar o espelho e perder a edicao na proxima geracao.

Uso tipico, a partir da raiz do repositorio:

    python3 tools/gerar-espelhos.py

Caminhos e commit de referencia podem vir de argumento ou de variavel de
ambiente -- o padrao do vault serve para a maquina de origem, mas nao e
assumido como verdade: o script falha com mensagem clara se ele nao existir.
"""
import argparse
import datetime
import io
import os
import re
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
RAIZ = os.path.dirname(AQUI)

VAULT_PADRAO = os.environ.get(
    "WIFILENS_VAULT",
    os.path.join(os.path.expanduser("~"), "Databook", "Projetos", "WiFiLens"),
)
OUT_PADRAO = os.environ.get("WIFILENS_DOCS", os.path.join(RAIZ, "docs"))
# Commit do codigo ao qual os espelhos foram alinhados. NAO e o HEAD: o commit
# que publica o espelho vem depois dele, entao derivar do HEAD daria circular.
REF_PADRAO = os.environ.get("WIFILENS_REF_COMMIT", "ae4b7d3")

# wikilink alvo -> (texto, destino_relativo_ou_None)
TARGETS = {
    "00 - Hub Central — WiFiLens": ("Hub WiFiLens (Databook)", None),
    "02 - Especificação Técnica e Arquitetura (Dual-Mode)": ("Especificação Técnica", "SPECIFICATION.md"),
    "03 - Diário do Projeto (Técnico, Reflexões e Evolução)": ("Diário do Projeto (Databook)", None),
    "04 - Backlog v2 (Execução, Dívidas Técnicas e Validação)": ("Backlog de Execução", "BACKLOG.md"),
    "Projetos/WiFiLens/01 - Backlog e Roadmap (Épicos, Decisões e Critérios de Aceite)": ("Backlog v1 — exploratório (Databook)", None),
    "WiFiLens_CLAUDE": ("WiFiLens_CLAUDE (Databook)", None),
}

WIKILINK = re.compile(r"\[\[([^\]|]+?)(?:\|([^\]]*?))?\]\]")


def resolve(m):
    target = m.group(1).strip()
    label = (m.group(2) or "").strip()
    text, href = TARGETS.get(target, (target, None))
    # remove emoji/setas decorativos do rotulo vindo do Obsidian.
    # o '§' fica na classe permitida de proposito: sem isso, '§3' virava '3'.
    if label:
        label = re.sub(r"^[^\w`(§]+\s*", "", label).strip()
        label = re.sub(r"\s*[➡️⬅️]+$", "", label).strip()
    shown = label or text
    if href:
        return "[%s](%s)" % (shown, href)
    if label and TARGETS.get(target) and not label.endswith("(Databook)"):
        return "**%s** *(Databook)*" % shown
    return "**%s**" % shown


def convert(vault, src_name, h1, preamble):
    caminho = os.path.join(vault, src_name)
    if not os.path.isfile(caminho):
        sys.exit("nota nao encontrada: %s\n(ajuste --vault ou WIFILENS_VAULT)" % caminho)
    raw = io.open(caminho, encoding="utf-8").read()

    # 1) remove frontmatter YAML
    if raw.startswith("---\n"):
        raw = raw.split("\n---\n", 1)[1].lstrip("\n")

    # 2) remove a linha de navegacao do Obsidian (e o '>' orfao seguinte)
    lines = raw.split("\n")
    out, skip_orphan = [], False
    for ln in lines:
        if ln.startswith("> **Navegação:**"):
            skip_orphan = True
            continue
        if skip_orphan and ln.strip() == ">":
            continue
        skip_orphan = False
        out.append(ln)
    raw = "\n".join(out)

    # 3) troca o H1 do Obsidian pelo titulo do repositorio
    raw = re.sub(r"^# .*$", h1, raw, count=1, flags=re.M)

    # 4) resolve wikilinks
    raw = WIKILINK.sub(resolve, raw)

    # 5) preambulo
    raw = raw.replace(h1, h1 + "\n\n" + preamble, 1)

    raw = re.sub(r"\n{4,}", "\n\n\n", raw).rstrip() + "\n"
    return raw


def nota_de_espelho(data, ref):
    return (
        "> ⚠️ **Documento espelhado.** A fonte da verdade é o Databook (Obsidian), vault `Databook`,\n"
        "> pasta `Projetos/WiFiLens`. Este arquivo é gerado a partir de lá — edite a nota original,\n"
        "> não este espelho. Última geração: **%s**, commit de referência `%s`.\n" % (data, ref)
    )


def main():
    p = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    p.add_argument("--vault", default=VAULT_PADRAO,
                   help="pasta das notas no vault (padrao: %(default)s)")
    p.add_argument("--out", default=OUT_PADRAO,
                   help="pasta de saida dos espelhos (padrao: %(default)s)")
    p.add_argument("--ref-commit", default=REF_PADRAO,
                   help="commit de codigo ao qual os espelhos estao alinhados (padrao: %(default)s)")
    p.add_argument("--data", default=datetime.date.today().isoformat(),
                   help="data da geracao, ISO (padrao: hoje)")
    args = p.parse_args()

    if not os.path.isdir(args.vault):
        sys.exit("vault nao encontrado: %s\n(use --vault ou WIFILENS_VAULT)" % args.vault)
    if not os.path.isdir(args.out):
        sys.exit("pasta de saida nao encontrada: %s" % args.out)

    mirror = nota_de_espelho(args.data, args.ref_commit)

    spec = convert(
        args.vault,
        "02 - Especificação Técnica e Arquitetura (Dual-Mode).md",
        "# WiFiLens — Especificação Técnica e Arquitetura (Dual-Mode)",
        mirror
        + "\n"
        + "Aplicativo Android para Engenharia e QA de conectividade Wi-Fi. Descreve o **alvo** do\n"
        + "projeto: requisitos `RF-01`–`RF-32`, `RNF-01`–`RNF-04`, arquitetura Dual-Mode, integração\n"
        + "NDK e Ponte ADB. O estado de execução fica em [BACKLOG.md](BACKLOG.md).\n",
    )

    backlog = convert(
        args.vault,
        "04 - Backlog v2 (Execução, Dívidas Técnicas e Validação).md",
        "# WiFiLens — Backlog de Execução",
        mirror
        + "\n"
        + "Backlog escrito **a partir do código existente**, não da intenção original. O requisito que\n"
        + "cada épico atende está em [SPECIFICATION.md](SPECIFICATION.md).\n",
    )

    io.open(os.path.join(args.out, "SPECIFICATION.md"), "w", encoding="utf-8").write(spec)
    io.open(os.path.join(args.out, "BACKLOG.md"), "w", encoding="utf-8").write(backlog)
    print("gerados em %s (data %s, ref %s)" % (args.out, args.data, args.ref_commit))


if __name__ == "__main__":
    main()

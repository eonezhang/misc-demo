#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成封版快照 dist/seal-manifest.txt —— 各方共读同一份，避免"快照落后于回传"。

只读脚本：不修改任何封版文件。权威基线来自 dist/seal.json（由
build-standalone.py --write-seal 在写作截止 T 写入）。
"""

import hashlib
import json
import pathlib
import time

HERE = pathlib.Path(__file__).resolve().parent       # docs/design-system/dist/
ROOT = HERE.parent                                   # docs/design-system/
PRODUCT = ROOT.parent.parent                         # 工作区根目录

DS_FILES = [
    "00-需求摘要.md", "DESIGN-SYSTEM.md", "AUDIT.md",
    "design-tokens.css", "tokens.json",
    "design-system.html", "design-system.css", "design-system.js",
]
PRODUCT_FILES = [
    "index.html", "admin.html", "app.js", "admin.js",
    "styles.css", "admin.css", "i18n.js",
]


def md5(p: pathlib.Path) -> str:
    return hashlib.md5(p.read_bytes()).hexdigest()


def lines(p: pathlib.Path) -> int:
    with p.open(encoding="utf-8") as f:
        return sum(1 for _ in f)


def mtime(p: pathlib.Path) -> str:
    return time.strftime("%Y-%m-%d %H:%M:%S", time.localtime(p.stat().st_mtime))


def main() -> int:
    seal = json.loads((HERE / "seal.json").read_text(encoding="utf-8"))
    out: list[str] = []
    out.append("=" * 74)
    out.append("DESIGN SYSTEM — SEAL MANIFEST")
    out.append("=" * 74)
    out.append(f"T (write cutoff) : {seal['sealedAt']} +0800")
    out.append(f"Sealed by        : {seal['sealedBy']}")
    out.append(f"Generated at     : {time.strftime('%Y-%m-%d %H:%M:%S %z')}")
    out.append("Authoritative    : dist/seal.json (build-input baseline)")
    out.append("")
    out.append("--- 1. BUILD INPUTS (authoritative, from seal.json) ---")
    for name, h in seal["files"].items():
        out.append(f"  {name:<24} {h}")
    out.append("")
    out.append("--- 2. ALL DESIGN-SYSTEM FILES (MD5 / lines / mtime) ---")
    for name in DS_FILES:
        p = ROOT / name
        out.append(f"  {name:<24} {md5(p)}  {lines(p):>5}  {mtime(p)}")
    out.append("")
    out.append("--- 3. PRODUCT FILES (must be zero-change during DS work) ---")
    for name in PRODUCT_FILES:
        p = PRODUCT / name
        out.append(f"  {name:<24} {md5(p)}  {mtime(p)}")
    out.append("")
    out.append("--- 4. VERIFICATION ---")
    drift = [n for n, h in seal["files"].items() if md5(ROOT / n) != h]
    out.append(f"  {'OK' if not drift else 'DRIFT'}  build inputs vs seal: "
               + ("all 4 match" if not drift else ", ".join(drift)))
    out.append("=" * 74)

    manifest = HERE / "seal-manifest.txt"
    manifest.write_text("\n".join(out) + "\n", encoding="utf-8")
    print(f"wrote {manifest}")
    print("\n".join(out))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

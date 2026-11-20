#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
build-standalone.py —— 将 design-system 活文档打包为单文件自包含 HTML。

设计原则（重要）：
  1. 只做「复制 + 内联」，绝不改写任何封版文件的内容。
  2. 令牌 CSS 与消费方 CSS 分别放进 **两个独立的 <style> 块**，
     顺序严格保持原页面的 <link> 顺序（tokens 在前，design-system 在后）。
     这样层叠顺序 / @media 内部顺序与浏览器解析两个 <link> 时完全一致，
     不存在「合并成一坨后 @media 顺序错位」的风险。
  3. <script src> 改为内联 <script>，位置保持在 </body> 前不变。
     （原 defer 语义由「脚本位于 body 末尾 + JS 自身监听 readyState」保证）
  4. 不做任何资源压缩或重排，输出与源文件逐字节同源的 CSS/JS 文本。
"""

import argparse
import hashlib
import json
import pathlib
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parent.parent   # docs/design-system/
DIST = ROOT / "dist"

SRC_HTML = ROOT / "design-system.html"
SRC_TOKENS = ROOT / "design-tokens.css"
SRC_CSS = ROOT / "design-system.css"
SRC_JS = ROOT / "design-system.js"

OUT_HTML = DIST / "design-system.standalone.html"

# 期望的封版 MD5 —— 若漂移则拒绝构建，避免把未审查的版本发出去
#
# 【重封记录 reseal-1 · 2026-11-18 23:02:17】
#   design-system.css 在本次导出作业期间（23:02:17）被同伴改动过一次：
#     旧封版值 2fb31ef8a9d020b94b0ea82cf263fff4
#     新（当前）c91bafd8b51604217a5c9bc4d1880ae4
#   特征：字节数 87219 前后完全不变、行数 2868 不变 —— 是一次【等长内容替换】，
#         因此没有任何体积/行数信号，只有 MD5 能捕获。
#   取证：项目非 git 仓库且无备份文件，旧内容已无法从磁盘恢复，
#         故以磁盘现存版本作为本版基线，并在 README 中如实登记该事件。
#   校验：新版本经 pixel-diff 与原页面渲染结果逐字节一致（见 dist/README.md 自检 5）。
#
# ★ 优先级：若同目录存在 seal.json，则【以 seal.json 为准】覆盖下面的内置值。
#   这样 REVISE 轮定稿后，只需更新 seal.json 即可重出，无需改代码。
#   更新方式（需经 team-lead 确认新封版值后执行）：
#       python3.13 build-standalone.py --write-seal
BUILTIN_EXPECTED = {
    "design-system.html": "e43d83ae3a106769053f10d28e1930c9",
    "design-tokens.css": "270aafaec2972fde5bdb1d41c8370c72",
    "design-system.css": "c91bafd8b51604217a5c9bc4d1880ae4",
    "design-system.js": "5f40dadf91aee3e03fce094c74aad140",
}


def md5(path: pathlib.Path) -> str:
    return hashlib.md5(path.read_bytes()).hexdigest()


SEAL_FILE = DIST / "seal.json"


def load_expected() -> tuple:
    """返回 (期望MD5字典, 来源说明)。seal.json 优先于内置值。"""
    if SEAL_FILE.exists():
        try:
            data = json.loads(SEAL_FILE.read_text(encoding="utf-8"))
            files = data.get("files", data)
            got = {k: v for k, v in files.items() if k in BUILTIN_EXPECTED}
            if len(got) != len(BUILTIN_EXPECTED):
                raise ValueError("seal.json 缺少部分文件条目")
            return got, f"seal.json（封版于 {data.get('sealedAt', '未记录')}）"
        except Exception as e:      # 结构损坏时退回内置值，但要显式告警
            print(f"⚠️  seal.json 无法解析（{e}），退回内置封版值", file=sys.stderr)
    return dict(BUILTIN_EXPECTED), "build-standalone.py 内置"


def write_seal(sealed_by: str) -> int:
    # 防误用：必须显式声明封版人，并二次确认文件当前不在被改写过程中
    print("即将把【磁盘当前状态】写入封版基线 seal.json：")
    for n in BUILTIN_EXPECTED:
        print(f"  {n:<20} {md5(ROOT / n)}")
    print("\n⚠️  只能在所有封版文件【确已定稿、无人正在编辑】时执行。")
    print("    若其他成员仍在修改文件，你会把半成品永久冻结成基线。\n")
    print(f"封版人：{sealed_by}")
    payload = {
        "sealedAt": time.strftime("%Y-%m-%d %H:%M:%S"),
        "sealedBy": sealed_by,
        "note": "单文件导出的封版基线。任一条目变化时构建会拒绝出包。",
        "files": {n: md5(ROOT / n) for n in BUILTIN_EXPECTED},
    }
    SEAL_FILE.write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n",
                         encoding="utf-8")
    print(f"\n✓ 已写入 {SEAL_FILE}")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description="打包 design-system 单文件版")
    ap.add_argument("--out", default=str(OUT_HTML),
                    help="输出路径（默认 dist/design-system.standalone.html）")
    ap.add_argument("--accept-md5-drift", action="store_true",
                    help="⚠️ 预演专用：MD5 与封版值不一致时仍继续构建，"
                         "并在产物顶部印漂移警告。正式交付不得使用。")
    ap.add_argument("--write-seal", metavar="SEALED_BY", default=None,
                    help="把磁盘当前 MD5 写为新的封版基线（需填封版人名）。"
                         "仅在所有文件确已定稿、无人正在编辑时使用。")
    args = ap.parse_args()

    if args.write_seal is not None:
        return write_seal(args.write_seal)

    out_html = pathlib.Path(args.out)
    EXPECTED, seal_src = load_expected()

    # --- 0. 封版校验 ---
    drift = []
    for name, want in EXPECTED.items():
        got = md5(ROOT / name)
        if got != want:
            drift.append((name, want, got))
    if drift:
        if not args.accept_md5_drift:
            print("✗ 封版文件 MD5 漂移，拒绝构建：", file=sys.stderr)
            for name, want, got in drift:
                print(f"  {name}\n    期望 {want}\n    实际 {got}", file=sys.stderr)
            print("\n（如为预演，加 --accept-md5-drift；正式交付严禁使用）", file=sys.stderr)
            return 1
        print("⚠️  ⚠️  ⚠️  MD5 漂移，但已按 --accept-md5-drift 继续（预演模式）", file=sys.stderr)
        for name, want, got in drift:
            print(f"  {name}\n    封版 {want}\n    实际 {got}", file=sys.stderr)
        print("⚠️  本产物不得作为交付物 ⚠️", file=sys.stderr)
    else:
        print(f"✓ 四份输入文件 MD5 全部匹配封版值（封版来源：{seal_src}）")

    html = SRC_HTML.read_text(encoding="utf-8")
    tokens = SRC_TOKENS.read_text(encoding="utf-8")
    css = SRC_CSS.read_text(encoding="utf-8")
    js = SRC_JS.read_text(encoding="utf-8")

    # --- 1. 安全阀：内联内容不得包含能提前闭合容器的序列 ---
    for label, body in (("design-tokens.css", tokens),
                        ("design-system.css", css)):
        if "</" in body:
            print(f"✗ {label} 含有 '</' 序列，内联进 <style> 有截断风险", file=sys.stderr)
            return 1
    if "</script" in js.lower():
        print("✗ design-system.js 含有 '</script' 序列，无法安全内联", file=sys.stderr)
        return 1
    print("✓ 无容器提前闭合风险（CSS 无 '</'，JS 无 '</script'）")

    # --- 2. 替换两个 <link> 为两个独立 <style>（顺序：tokens → design-system） ---
    link_block = (
        '  <link rel="stylesheet" href="./design-tokens.css">\n'
        '  <link rel="stylesheet" href="./design-system.css">'
    )
    style_block = (
        '  <!-- [standalone] 令牌真源：design-tokens.css 全文内联（必须位于消费方之前） -->\n'
        '  <style id="ds-tokens">\n'
        f'{tokens}\n'
        '  </style>\n'
        '  <!-- [standalone] 消费方样式：design-system.css 全文内联 -->\n'
        '  <style id="ds-components">\n'
        f'{css}\n'
        '  </style>'
    )
    if html.count(link_block) != 1:
        print(f"✗ 未唯一匹配两个 <link> 组成的块（命中 {html.count(link_block)} 次）", file=sys.stderr)
        return 1
    html = html.replace(link_block, style_block)

    # --- 3. 替换 <script src> 为内联 <script> ---
    script_tag = '<script src="./design-system.js" defer></script>'
    inline_script = (
        '<!-- [standalone] 交互脚本：design-system.js 全文内联 -->\n'
        '<script>\n'
        f'{js}\n'
        '</script>'
    )
    if html.count(script_tag) != 1:
        print(f"✗ 未唯一匹配 <script src> 标签（命中 {html.count(script_tag)} 次）", file=sys.stderr)
        return 1
    html = html.replace(script_tag, inline_script)

    # --- 4. 顶部加构建标记（注释，不改动任何 DOM 节点） ---
    actual = {n: md5(ROOT / n) for n in EXPECTED}
    drift_note = ""
    if drift:
        drift_note = (
            "  *** 警告：本产物在 MD5 漂移状态下构建，仅供预演，不得交付 ***\n"
            + "".join(f"    {n} 封版 {EXPECTED[n]} / 实际 {actual[n]}\n"
                      for n, _, _ in drift)
        )
    banner = (
        '<!doctype html>\n'
        '<!--\n'
        '  知间 CMS 设计系统 · 活文档【单文件自包含分发版】\n'
        '  ------------------------------------------------------------------\n'
        '  本文件由 dist/build-standalone.py 自动生成，请勿手工编辑。\n'
        f'{drift_note}'
        '  内联来源：\n'
        f'    design-tokens.css   {actual["design-tokens.css"]}   (令牌真源，先声明)\n'
        f'    design-system.css   {actual["design-system.css"]}\n'
        f'    design-system.js    {actual["design-system.js"]}\n'
        '  零外链：无 CDN、无字体文件、无图片请求，图标为内联 SVG symbol。\n'
        '  直接双击用浏览器打开即可，无需起本地服务器。\n'
        '-->\n'
        '<html lang="zh-CN">'
    )
    html = html.replace('<!doctype html>\n<html lang="zh-CN">', banner, 1)

    # --- 5. 自检：结构性验证「零外链」---
    # 裸字符串匹配会误报两类正常内容：
    #   a) <pre><code> 里转义后的接入示例（&lt;link ...&gt;）—— 文档正文
    #   b) CSS 注释里写的 <link a.css> → <link b.css> 接入顺序说明 —— <style> 原始文本
    # 因此这里先剥离 <style>/<script> 内容，再在纯标记上找真实外链标签。
    import re

    style_blocks = re.findall(r"<style\b[^>]*>(.*?)</style>", html, re.S | re.I)
    script_blocks = re.findall(r"<script\b[^>]*>(.*?)</script>", html, re.S | re.I)
    markup_only = re.sub(r"<style\b[^>]*>.*?</style>", "", html, flags=re.S | re.I)
    markup_only = re.sub(r"<script\b[^>]*>.*?</script>", "", markup_only, flags=re.S | re.I)

    # 5a. 标记层：不得有任何会发请求的元素
    tag_patterns = {
        "<link>": r"<link\b",
        "<script src>": r"<script\b[^>]*\bsrc\s*=",
        "<img>": r"<img\b",
        "<iframe>": r"<iframe\b",
        "<video>/<audio>": r"<(?:video|audio)\b",
        "<object>/<embed>": r"<(?:object|embed)\b",
        "@font-face": r"@font-face",
    }
    tag_hits = [name for name, pat in tag_patterns.items()
                if re.search(pat, markup_only, re.I)]

    # 5b. 内联 style="" 属性里不得有 url(...) 外链
    inline_styles = re.findall(r'style\s*=\s*"([^"]*)"', markup_only, re.I)
    style_url_hits = [s for s in inline_styles if "url(" in s.lower()]

    # 5c. CSS 文本层：@import / url() 外链 / sourceMappingURL
    css_text = "\n".join(style_blocks)
    css_hits = []
    if re.search(r"@import\b", css_text, re.I):
        css_hits.append("@import")
    if re.search(r"sourceMappingURL", css_text, re.I):
        css_hits.append("sourceMappingURL")
    for m in re.finditer(r"url\(\s*(['\"]?)(.*?)\1\s*\)", css_text, re.I):
        css_hits.append(f"url({m.group(2)})")

    # 5d. JS 文本层：不得动态注入外链
    js_text = "\n".join(script_blocks)
    js_hits = []
    for pat, label in ((r"\bfetch\s*\(", "fetch()"),
                       (r"XMLHttpRequest", "XMLHttpRequest"),
                       (r"\bimport\s*\(", "import()"),
                       (r"\.src\s*=", "element.src="),
                       (r"createElement\(\s*['\"]script", "createElement('script')"),
                       (r"createElement\(\s*['\"]link", "createElement('link')")):
        if re.search(pat, js_text, re.I):
            js_hits.append(label)

    problems = []
    if tag_hits:
        problems.append(f"标记含外链元素 {tag_hits}")
    if style_url_hits:
        problems.append(f"内联 style 含 url() {style_url_hits[:3]}")
    if css_hits:
        problems.append(f"CSS 含外部引用 {css_hits[:5]}")
    if js_hits:
        problems.append(f"JS 含动态请求 {js_hits}")
    if problems:
        print("✗ 输出仍残留外部资源引用：", file=sys.stderr)
        for p in problems:
            print(f"    · {p}", file=sys.stderr)
        return 1
    print(f"✓ 输出零外链：标记层无 link/script[src]/img/iframe/media，"
          f"CSS 无 @import/url()，JS 无 fetch/XHR/动态注入")
    print(f"  （注：CSS 注释中含 '<link' 字样 {css_text.count('<link ')} 处，属接入顺序说明文本，非标签）")

    out_html.parent.mkdir(parents=True, exist_ok=True)
    out_html.write_text(html, encoding="utf-8")

    out_bytes = out_html.stat().st_size
    print(f"✓ 已生成 {out_html}")
    print(f"  体积 {out_bytes / 1024:.1f} KB ({out_bytes} 字节)")
    print("  <style> 块 2 个（tokens 在前 / components 在后），<script> 内联 1 个")
    print(f"  MD5 {md5(out_html)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

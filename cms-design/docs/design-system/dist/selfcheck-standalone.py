#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
selfcheck-standalone.py —— 对单文件自包含版做 6 项交付自检。

用法：
  python3.13 selfcheck-standalone.py <目标 html 绝对路径>

检查项：
  1. 零 console error / pageerror / requestfailed / HTTP>=400，且子资源请求数 == 0
  2. 浅色→深色切换有效（body 背景 252,251,248 ↔ 21,25,23），localStorage 写入 zhijian-theme=dark
  3. 目录锚点可点击跳转（3 个不同章节，hash 变化 + 目标进入视口）
  4. 1440px / 390px 两视口无横向溢出
  5. 抽查 5 个组件区块确有渲染内容
  6. 报告文件体积
"""

import json
import pathlib
import sys

from playwright.sync_api import sync_playwright

CHROME = ("/Users/eonezhang/Library/Caches/ms-playwright/chromium-1248/"
          "chrome-mac-arm64/Google Chrome for Testing.app/"
          "Contents/MacOS/Google Chrome for Testing")

LIGHT_BG = "rgb(252, 251, 248)"
DARK_BG = "rgb(21, 25, 23)"


def body_bg(page):
    return page.evaluate(
        "() => { const s = getComputedStyle(document.body); "
        "return s.backgroundColor; }"
    )


def main() -> int:
    if len(sys.argv) < 2:
        print("用法: selfcheck-standalone.py <html 绝对路径>", file=sys.stderr)
        return 2
    target = pathlib.Path(sys.argv[1]).resolve()
    if not target.exists():
        print(f"✗ 文件不存在: {target}", file=sys.stderr)
        return 2
    url = target.as_uri()

    results = []   # (编号, 名称, 通过?, 详情)
    size_kb = target.stat().st_size / 1024

    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path=CHROME, headless=True)

        # ================= 检查 1：控制台与网络洁净度 =================
        ctx = browser.new_context(viewport={"width": 1440, "height": 900})
        page = ctx.new_page()

        console_errors, page_errors, failed_reqs = [], [], []
        bad_status, subresource_reqs = [], []

        def on_console(msg):
            if msg.type in ("error", "warning"):
                if msg.type == "error":
                    console_errors.append(msg.text)
                else:
                    # warning 单独记，不算失败但要看
                    pass

        page.on("console", on_console)
        page.on("pageerror", lambda e: page_errors.append(str(e)))
        page.on("requestfailed",
                lambda r: failed_reqs.append(
                    f"{r.url} :: {r.failure}"))

        def on_response(resp):
            if resp.status >= 400:
                bad_status.append(f"{resp.status} {resp.url}")

        page.on("response", on_response)

        def on_request(req):
            # 主文档自身的导航请求不算「子资源」
            if req.resource_type != "document":
                subresource_reqs.append(f"{req.resource_type} {req.url}")

        page.on("request", on_request)

        page.goto(url, wait_until="load")
        page.wait_for_timeout(700)   # 给 JS 初始化与滚动高亮留时间

        ok1 = not console_errors and not page_errors \
            and not failed_reqs and not bad_status \
            and len(subresource_reqs) == 0
        d1 = (f"console error={len(console_errors)} "
              f"pageerror={len(page_errors)} "
              f"requestfailed={len(failed_reqs)} "
              f"HTTP>=400={len(bad_status)} "
              f"子资源请求={len(subresource_reqs)}")
        if not ok1:
            d1 += "\n" + json.dumps(
                {"console": console_errors[:5], "pageerror": page_errors[:5],
                 "failed": failed_reqs[:5], "bad": bad_status[:5],
                 "sub": subresource_reqs[:5]},
                ensure_ascii=False, indent=2)
        results.append(("1", "零错误 + 子资源请求数为 0", ok1, d1))

        # ================= 检查 2：主题切换 =================
        bg_light = body_bg(page)
        theme_attr_light = page.evaluate(
            "() => document.documentElement.dataset.themeResolved")

        page.click("#themeToggle")
        page.wait_for_timeout(450)
        bg_dark = body_bg(page)
        theme_attr_dark = page.evaluate(
            "() => document.documentElement.dataset.themeResolved")
        stored = page.evaluate(
            "() => { try { return localStorage.getItem('zhijian-theme'); } "
            "catch(e) { return 'ERR:' + e.message; } }")
        aria_pressed = page.get_attribute("#themeToggle", "aria-pressed")

        ok2 = (bg_light == LIGHT_BG and bg_dark == DARK_BG
               and stored == "dark" and theme_attr_dark == "dark")
        results.append((
            "2", "浅色→深色切换 + localStorage", ok2,
            f"浅色 body={bg_light}（期望 {LIGHT_BG}，data-theme-resolved={theme_attr_light}）；"
            f"深色 body={bg_dark}（期望 {DARK_BG}，data-theme-resolved={theme_attr_dark}）；"
            f"localStorage zhijian-theme={stored!r}；aria-pressed={aria_pressed}"))

        # 恢复浅色，避免影响后续视觉断言
        page.click("#themeToggle")
        page.wait_for_timeout(350)
        restored = body_bg(page)

        # ================= 检查 3：目录锚点跳转 =================
        # 说明 1：本页目录是「章节级」9 个锚点（overview/color/type/spacing/
        #         elevation/icon/components/context/migration）。组件级的 c-* 锚点
        #         挂在 <h3> 上，不在侧栏目录里，因此这里用真实目录锚点验证。
        # 说明 2：CSS 里有 html{scroll-behavior:smooth}，跨 1~3 万像素的平滑滚动
        #         实测需要 1.8s 以上。因此不能用固定 sleep，必须等滚动真正稳定，
        #         否则会在动画中途测量、误判为「没跳转」。
        SETTLE_JS = """() => new Promise((resolve) => {
            let last = window.scrollY, stable = 0, frames = 0;
            function tick() {
                frames++;
                if (window.scrollY === last) { stable++; }
                else { stable = 0; last = window.scrollY; }
                // 连续 10 帧不动视为稳定；最多等 240 帧（约 4s）兜底
                if (stable >= 10 || frames > 240) return resolve(window.scrollY);
                requestAnimationFrame(tick);
            }
            requestAnimationFrame(tick);
        })"""

        anchor_targets = [("color", "02 色彩"), ("components", "07 核心组件"),
                          ("migration", "09 迁移与协作")]
        anchor_report, anchor_ok = [], True
        for sid, label in anchor_targets:
            page.evaluate("() => window.scrollTo(0, 0)")
            page.wait_for_timeout(200)
            link = page.query_selector(f'.doc-toc__link[href="#{sid}"]')
            if link is None:
                anchor_ok = False
                anchor_report.append(f"{label}(#{sid}): ✗ 目录中找不到该链接")
                continue
            link.click()
            page.wait_for_timeout(120)
            try:
                settled_y = page.evaluate(SETTLE_JS)
            except Exception:
                settled_y = -1
            hash_now = page.evaluate("() => location.hash")
            in_view = page.evaluate(
                """(id) => {
                    const el = document.getElementById(id);
                    if (!el) return null;
                    const r = el.getBoundingClientRect();
                    return { top: Math.round(r.top), bottom: Math.round(r.bottom),
                             vh: window.innerHeight,
                             scrollY: Math.round(window.scrollY),
                             visible: r.bottom > 0 && r.top < window.innerHeight };
                }""", sid)
            # 合格标准：hash 正确 + 目标确实进入视口 + 落在视口上 40% 区域内
            good = (hash_now == f"#{sid}" and in_view
                    and in_view["visible"]
                    and -2 <= in_view["top"] <= in_view["vh"] * 0.4)
            anchor_ok = anchor_ok and bool(good)
            anchor_report.append(
                f"{label}(#{sid}): hash={hash_now} "
                f"scrollY={in_view['scrollY'] if in_view else 'N/A'} "
                f"目标top={in_view['top'] if in_view else 'N/A'}px "
                f"(视口{in_view['vh'] if in_view else 'N/A'}px) "
                f"{'✓' if good else '✗'}")
        results.append(("3", "目录锚点跳转（3 个章节）", anchor_ok,
                        "；".join(anchor_report)))

        # ================= 检查 5：5 个组件区块渲染内容 =================
        # （在 1440 视口下做，先回到顶部）
        # 结构说明：组件区块形如
        #   <h3 class="doc-h3" id="c-button">B1 · Button</h3>
        #   <p class="doc-p">…</p>
        #   <div class="demo">…实际控件…</div>
        # 即 demo 是 h3 的【兄弟节点】而非后代，所以探针必须按兄弟链收集，
        # 直到下一个 h3.doc-h3 为止。
        page.evaluate("() => window.scrollTo(0, 0)")
        page.wait_for_timeout(250)

        probes = [
            ("c-button", "按钮状态", ".ds-btn"),
            ("c-input", "输入状态", "input, textarea, .ds-input, .ds-select"),
            ("c-badge", "状态 Pill", ".ds-pill, .ds-badge, .ds-tag"),
            ("c-table", "表格", "table, .ds-table"),
            ("c-breadcrumb", "面包屑", ".ds-breadcrumb, ol, nav"),
        ]
        comp_report, comp_ok = [], True
        for sid, label, sel in probes:
            info = page.evaluate(
                """([id, sel]) => {
                    const head = document.getElementById(id);
                    if (!head) return { err: '锚点 h3 缺失' };
                    // 收集该组件区块：h3 之后、下一个 h3.doc-h3 之前的所有兄弟节点
                    const block = [head];
                    let n = head.nextElementSibling;
                    while (n && !(n.tagName === 'H3'
                                  && n.classList.contains('doc-h3'))) {
                        block.push(n);
                        n = n.nextElementSibling;
                    }
                    // 在这些节点及其后代里找目标控件
                    let total = 0, rendered = 0, sample = '';
                    for (const node of block) {
                        const cands = [];
                        if (node.matches && node.matches(sel)) cands.push(node);
                        cands.push(...node.querySelectorAll(sel));
                        for (const c of cands) {
                            total++;
                            const r = c.getBoundingClientRect();
                            if (r.width > 2 && r.height > 2) {
                                rendered++;
                                if (!sample) {
                                    sample = (c.textContent || '')
                                        .replace(/\\s+/g, ' ')
                                        .trim().slice(0, 34);
                                }
                            }
                        }
                    }
                    // 区块高度与文本量（用于证明「不是空壳」）
                    let top = Infinity, bottom = -Infinity, text = '';
                    for (const node of block) {
                        const r = node.getBoundingClientRect();
                        if (r.height > 0) {
                            top = Math.min(top, r.top);
                            bottom = Math.max(bottom, r.bottom);
                        }
                        text += (node.textContent || '');
                    }
                    return {
                        blocks: block.length - 1,
                        total, rendered,
                        blockH: Number.isFinite(top) ? Math.round(bottom - top) : 0,
                        textLen: text.trim().length,
                        sample
                    };
                }""", [sid, sel])
            good = (info.get("err") is None
                    and info["rendered"] > 0
                    and info["blockH"] > 200
                    and info["textLen"] > 100)
            comp_ok = comp_ok and good
            if info.get("err"):
                comp_report.append(f"{label}: ✗ {info['err']}")
            else:
                comp_report.append(
                    f"{label}: 区块内 {info['blocks']} 个兄弟节点，"
                    f"命中 {info['rendered']}/{info['total']} 个可见控件，"
                    f"区块高 {info['blockH']}px，文本 {info['textLen']} 字"
                    + (f"，样例「{info['sample']}」" if info['sample'] else "")
                    + ("" if good else "  ✗ 疑似空壳"))
        results.append(("5", "5 个组件区块渲染内容", comp_ok,
                        "\n      ".join(comp_report)))

        ctx.close()

        # ================= 检查 4：两视口无横向溢出 =================
        overflow_report, overflow_ok = [], True
        for w, h in ((1440, 900), (390, 844)):
            c2 = browser.new_context(viewport={"width": w, "height": h})
            pg = c2.new_page()
            pg.goto(url, wait_until="load")
            pg.wait_for_timeout(600)
            m = pg.evaluate(
                """() => ({
                    scrollW: document.documentElement.scrollWidth,
                    clientW: document.documentElement.clientWidth,
                    innerW: window.innerWidth,
                    bodyScrollW: document.body.scrollWidth
                })""")
            good = m["scrollW"] <= m["innerW"]
            overflow_ok = overflow_ok and good
            verdict = ("✓ 无横向溢出" if good
                       else f"✗ 横向溢出 {m['scrollW'] - m['innerW']}px")
            overflow_report.append(
                f"{w}px：scrollWidth={m['scrollW']} innerWidth={m['innerW']} "
                f"clientWidth={m['clientW']} → {verdict}")
            c2.close()
        results.append(("4", "1440/390 无横向溢出", overflow_ok,
                        "；".join(overflow_report)))

        browser.close()

    # ================= 检查 6：体积 =================
    ok6 = size_kb < 1024
    d6 = f"{size_kb:.1f} KB（{target.stat().st_size} 字节）" \
         + ("；< 1MB ✓" if ok6 else "；≥ 1MB ⚠️ 需说明原因")
    results.append(("6", "单文件体积", ok6, d6))

    # ================= 输出 =================
    order = sorted(results, key=lambda r: int(r[0]))
    print("=" * 74)
    print(f"单文件自检报告：{target.name}")
    print(f"目标：{url}")
    print("=" * 74)
    all_ok = True
    for num, name, ok, detail in order:
        all_ok = all_ok and ok
        print(f"\n[{num}] {name} —— {'✅ PASS' if ok else '❌ FAIL'}")
        print(f"    {detail}")
    print("\n" + "=" * 74)
    print(f"总判定：{'✅ 6/6 全部通过' if all_ok else '❌ 存在未通过项'}")
    print(f"（补充：检查 2 结束后已恢复浅色，body={restored}）")
    print("=" * 74)
    return 0 if all_ok else 1


if __name__ == "__main__":
    sys.exit(main())

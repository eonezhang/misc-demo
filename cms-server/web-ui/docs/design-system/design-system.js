/* ============================================================================
 * 知间设计系统 · 活文档交互  design-system.js
 * ----------------------------------------------------------------------------
 * 只做三件与「文档」有关的事，不写任何业务逻辑：
 *   ① 主题切换（复用产品的 localStorage 键与 data-theme-resolved 机制）
 *   ② 目录滚动高亮（aria-current 跟随当前章节）
 *   ③ 代码块复制
 * 依赖：无。零构建、零 CDN。
 * ========================================================================== */

(function () {
  'use strict';

  /* ---------------------------------------------------------------------- *
   * ① 主题切换
   * 机制与 index.html / admin.html 完全一致：
   *   localStorage['zhijian-theme'] ∈ {light, dark, system}
   *   → html[data-theme-resolved="light|dark"]
   * ------------------------------------------------------------------- */
  function initTheme() {
    var root = document.documentElement;
    var btn = document.getElementById('themeToggle');
    var meta = document.querySelector('meta[name="theme-color"]');

    function read() {
      var value = null;
      try { value = localStorage.getItem('zhijian-theme'); } catch (error) { value = null; }
      if (['light', 'dark', 'system'].indexOf(value) < 0) value = 'system';
      return value;
    }

    function resolve(preference) {
      if (preference === 'dark' || preference === 'light') return preference;
      try {
        return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
      } catch (error) { return 'light'; }
    }

    function apply(preference) {
      var resolved = resolve(preference);
      root.dataset.themePref = preference;
      root.dataset.themeResolved = resolved;
      if (meta) meta.content = resolved === 'dark' ? '#151917' : '#fcfbf8';
      if (btn) btn.setAttribute('aria-pressed', resolved === 'dark' ? 'true' : 'false');
    }

    apply(read());

    if (btn) {
      btn.addEventListener('click', function () {
        var next = root.dataset.themeResolved === 'dark' ? 'light' : 'dark';
        try { localStorage.setItem('zhijian-theme', next); } catch (error) { /* 隐私模式：仅本页生效 */ }
        apply(next);
      });
    }

    /* 用户未显式选择时，跟随系统变化 */
    try {
      var mq = window.matchMedia('(prefers-color-scheme: dark)');
      var onChange = function () {
        if (read() === 'system') apply('system');
      };
      if (mq.addEventListener) mq.addEventListener('change', onChange);
      else if (mq.addListener) mq.addListener(onChange);
    } catch (error) { /* 老浏览器忽略 */ }
  }

  /* ---------------------------------------------------------------------- *
   * ② 目录滚动高亮
   * ------------------------------------------------------------------- */
  function initToc() {
    var toc = document.getElementById('docToc');
    if (!toc) return;

    var links = Array.prototype.slice.call(toc.querySelectorAll('.doc-toc__link'));
    if (!links.length) return;

    var sections = links
      .map(function (link) {
        var id = (link.getAttribute('href') || '').replace('#', '');
        var el = id ? document.getElementById(id) : null;
        return el ? { id: id, el: el, link: link } : null;
      })
      .filter(Boolean);

    if (!sections.length) return;

    var header = document.querySelector('.doc-header');
    var tocBar = toc;
    var ticking = false;

    function offset() {
      var h = header ? header.getBoundingClientRect().height : 0;
      /* 移动端目录条本身也是吸顶元素，需一并让位 */
      var styles = window.getComputedStyle(tocBar);
      var isBar = styles.position === 'sticky' && styles.flexDirection === 'row';
      var barH = isBar ? tocBar.getBoundingClientRect().height : 0;
      return h + barH + 24;
    }

    function mark(id) {
      links.forEach(function (link) {
        var active = link === id || (id && link.getAttribute('href') === '#' + id);
        if (active) link.setAttribute('aria-current', 'true');
        else link.removeAttribute('aria-current');
      });
    }

    function update() {
      ticking = false;
      var limit = offset();
      var current = sections[0].id;

      for (var i = 0; i < sections.length; i += 1) {
        if (sections[i].el.getBoundingClientRect().top - limit <= 1) current = sections[i].id;
      }

      /* 触底时强制高亮最后一节，避免最后一个短章节永远无法激活 */
      var doc = document.documentElement;
      var atBottom = window.innerHeight + window.pageYOffset >= doc.scrollHeight - 4;
      if (atBottom) current = sections[sections.length - 1].id;

      var match = null;
      for (var j = 0; j < sections.length; j += 1) {
        if (sections[j].id === current) { match = sections[j].link; break; }
      }
      if (match) mark(match.getAttribute('href').replace('#', ''));
    }

    function schedule() {
      if (ticking) return;
      ticking = true;
      window.requestAnimationFrame(update);
    }

    window.addEventListener('scroll', schedule, { passive: true });
    window.addEventListener('resize', schedule);
    update();

    /* 点击目录时立刻回写状态，不必等滚动停下 */
    links.forEach(function (link) {
      link.addEventListener('click', function () {
        var id = (link.getAttribute('href') || '').replace('#', '');
        if (id) mark(id);
      });
    });
  }

  /* ---------------------------------------------------------------------- *
   * ③ 代码块复制
   * ------------------------------------------------------------------- */
  function initCopy() {
    var buttons = document.querySelectorAll('[data-copy]');
    if (!buttons.length) return;

    function fallbackCopy(text) {
      var area = document.createElement('textarea');
      area.value = text;
      area.setAttribute('readonly', '');
      area.style.position = 'fixed';
      area.style.top = '-1000px';
      document.body.appendChild(area);
      area.select();
      var ok = false;
      try { ok = document.execCommand('copy'); } catch (error) { ok = false; }
      document.body.removeChild(area);
      return ok;
    }

    Array.prototype.forEach.call(buttons, function (btn) {
      var block = btn.closest('.code');
      var code = block ? block.querySelector('pre') : null;
      if (!code) return;

      btn.addEventListener('click', function () {
        var text = code.innerText.replace(/\s+$/, '');
        var done = function (ok) {
          var original = btn.getAttribute('data-label') || btn.textContent;
          btn.setAttribute('data-label', original);
          btn.textContent = ok ? '已复制' : '请手动选择';
          btn.setAttribute('data-copied', ok ? 'true' : 'false');
          window.setTimeout(function () {
            btn.textContent = original;
            btn.removeAttribute('data-copied');
          }, 1800);
        };

        if (navigator.clipboard && navigator.clipboard.writeText) {
          navigator.clipboard.writeText(text).then(function () { done(true); }, function () {
            done(fallbackCopy(text));
          });
        } else {
          done(fallbackCopy(text));
        }
      });
    });
  }

  /* ---------------------------------------------------------------------- *
   * ④ Tabs：roving tabindex + 方向键（P1-4 方案 A）
   *    role="tab" 一旦声明，读屏会承诺键盘可操作；因此必须真的可操作，
   *    否则「比不加 ARIA 更糟」。本实现只覆盖文档演示需要的三个动作：
   *    ←/→（或 ↑/↓）切换、Home/End 跳首尾、aria-controls 同步显隐面板。
   * ------------------------------------------------------------------- */
  function initTabs() {
    var lists = document.querySelectorAll('.ds-tabs[role="tablist"]');

    Array.prototype.forEach.call(lists, function (list) {
      var tabs = Array.prototype.slice.call(list.querySelectorAll('[role="tab"]'));
      if (!tabs.length) return;

      function panelOf(tab) {
        var id = tab.getAttribute('aria-controls');
        return id ? document.getElementById(id) : null;
      }

      function select(tab, moveFocus) {
        tabs.forEach(function (item) {
          var on = item === tab;
          item.setAttribute('aria-selected', on ? 'true' : 'false');
          item.tabIndex = on ? 0 : -1;
          var panel = panelOf(item);
          if (panel) panel.hidden = !on;
        });
        if (moveFocus) tab.focus();
      }

      var current = tabs.filter(function (item) {
        return item.getAttribute('aria-selected') === 'true';
      })[0] || tabs[0];

      tabs.forEach(function (item) { item.tabIndex = item === current ? 0 : -1; });

      tabs.forEach(function (tab) {
        tab.addEventListener('click', function () { select(tab, false); });

        tab.addEventListener('keydown', function (event) {
          var index = tabs.indexOf(tab);
          var last = tabs.length - 1;
          var next = null;

          if (event.key === 'ArrowRight' || event.key === 'ArrowDown') next = tabs[index === last ? 0 : index + 1];
          else if (event.key === 'ArrowLeft' || event.key === 'ArrowUp') next = tabs[index === 0 ? last : index - 1];
          else if (event.key === 'Home') next = tabs[0];
          else if (event.key === 'End') next = tabs[last];

          if (next) {
            event.preventDefault();
            select(next, true);
          }
        });
      });
    });
  }

  /* ---------------------------------------------------------------------- *
   * ⑤ Menu：方向键 + Home/End + Esc 归还焦点（P1-4 方案 A）
   *    Esc 的目标是「把焦点还给触发器」；演示里菜单没有触发器，
   *    因此约定触发器带 data-menu-trigger，找不到时退化为 blur。
   * ------------------------------------------------------------------- */
  function initMenus() {
    var menus = document.querySelectorAll('.ds-menu[role="menu"]');

    Array.prototype.forEach.call(menus, function (menu) {
      var items = Array.prototype.slice.call(menu.querySelectorAll('[role="menuitem"]:not([disabled])'));
      if (!items.length) return;

      function focusItem(target) {
        items.forEach(function (item) { item.tabIndex = item === target ? 0 : -1; });
        target.focus();
      }

      items.forEach(function (item, index) { item.tabIndex = index === 0 ? 0 : -1; });

      menu.addEventListener('keydown', function (event) {
        var index = items.indexOf(document.activeElement);
        if (index < 0) return;

        if (event.key === 'Escape') {
          event.preventDefault();
          var trigger = menu.getAttribute('data-menu-trigger');
          var el = trigger ? document.querySelector(trigger) : null;
          if (el) el.focus();
          else if (document.activeElement && document.activeElement.blur) document.activeElement.blur();
          return;
        }

        var next = null;
        var last = items.length - 1;
        if (event.key === 'ArrowDown') next = items[index === last ? 0 : index + 1];
        else if (event.key === 'ArrowUp') next = items[index === 0 ? last : index - 1];
        else if (event.key === 'Home') next = items[0];
        else if (event.key === 'End') next = items[last];

        if (next) {
          event.preventDefault();
          focusItem(next);
        }
      });

      /* 鼠标点进菜单项时，把 roving 位置同步过去 */
      menu.addEventListener('focusin', function (event) {
        var item = event.target.closest ? event.target.closest('[role="menuitem"]') : null;
        if (!item || items.indexOf(item) < 0) return;
        items.forEach(function (each) { each.tabIndex = each === item ? 0 : -1; });
      });
    });
  }

  /* ---------------------------------------------------------------------- *
   * 启动
   * ------------------------------------------------------------------- */
  function boot() {
    initTheme();
    initToc();
    initCopy();
    initTabs();
    initMenus();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();

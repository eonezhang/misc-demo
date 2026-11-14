/* 静态演示站共享数据与渲染工具。示例数据，仅用于界面演示。 */
window.CMS_DEMO = (function () {
  const photos = {
    garden:
      "https://images.unsplash.com/photo-1416879595882-3373a0480b5b?auto=format&fit=crop&w=1200&q=80",
    table:
      "https://images.unsplash.com/photo-1498837167922-ddd27525d352?auto=format&fit=crop&w=1200&q=80",
    tulips:
      "https://images.unsplash.com/photo-1520763185298-1b434c919102?auto=format&fit=crop&w=1200&q=80",
    field:
      "https://images.unsplash.com/photo-1470252649378-9c29740c9fa8?auto=format&fit=crop&w=1600&q=85",
    blossom:
      "https://images.unsplash.com/photo-1490750967868-88aa4486c946?auto=format&fit=crop&w=1200&q=80",
  };

  const articles = [
    {
      slug: "spring-garden-notes",
      title: "小小花园，大大欢喜",
      summary: "无论住在哪里，都能为绿意留出一方天地。这份笔记记录了从种子到花期的全过程。",
      columnCode: "garden",
      tags: [{ id: 1, name: "花园时光" }, { id: 2, name: "自然观察" }],
      publishedAt: "2026-03-12T08:00:00Z",
      views: 1820,
      accessPolicy: "PUBLIC",
      coverMediaUrl: photos.garden,
    },
    {
      slug: "slow-life-gift",
      title: "慢下来的美好，是给自己的礼物",
      summary: "温柔提醒自己，为重要的时刻留一些空间，不必把每一天都排满。",
      columnCode: "slow",
      tags: [{ id: 3, name: "慢生活" }],
      publishedAt: "2026-03-09T09:30:00Z",
      views: 964,
      accessPolicy: "PUBLIC",
      coverMediaUrl: photos.tulips,
    },
    {
      slug: "breakfast-from-table",
      title: "从一顿春日早餐开始",
      summary: "用应季食材和简单的美味，点亮每一天的清晨。",
      columnCode: "table",
      tags: [{ id: 4, name: "美食与餐桌" }],
      publishedAt: "2026-03-05T03:20:00Z",
      views: 2310,
      accessPolicy: "PUBLIC",
      coverMediaUrl: photos.table,
    },
    {
      slug: "quiet-morning-notes",
      title: "静心时刻：把清晨还给自己",
      summary: "十分钟的空白，能换来一整天的从容。",
      columnCode: "slow",
      tags: [{ id: 3, name: "慢生活" }, { id: 5, name: "静心时刻" }],
      publishedAt: "2026-02-28T02:10:00Z",
      views: 743,
      accessPolicy: "PUBLIC",
      coverMediaUrl: photos.field,
    },
    {
      slug: "roaming-notes",
      title: "漫游之地：把周末交给陌生的小路",
      summary: "不设目的地的散步，往往会遇见计划之外的风景。",
      columnCode: "roaming",
      tags: [{ id: 6, name: "漫游之地" }],
      publishedAt: "2026-02-20T10:00:00Z",
      views: 1288,
      accessPolicy: "PUBLIC",
      coverMediaUrl: photos.blossom,
    },
    {
      slug: "members-only-letter",
      title: "会员专属：写给常读者的信",
      summary: "这一篇仅对订阅会员开放，感谢你们一路同行。",
      columnCode: "slow",
      tags: [{ id: 3, name: "慢生活" }],
      publishedAt: "2026-02-15T04:00:00Z",
      views: 210,
      accessPolicy: "PROTECTED",
      coverMediaUrl: photos.tulips,
    },
    {
      slug: "window-light-journal",
      title: "窗边的光，替下午留了一页空白",
      summary: "把手机放远一点，让光线、植物和一杯温水重新成为时间的刻度。",
      columnCode: "slow",
      tags: [{ id: 7, name: "慢生活" }, { id: 8, name: "日常片段" }],
      publishedAt: "2026-03-14T06:40:00Z",
      views: 512,
      accessPolicy: "PUBLIC",
    },
    {
      slug: "small-table-rituals",
      title: "一张小桌子的仪式感",
      summary: "不需要复杂的布置，给每天的一餐留出一点认真，就足以让生活变得柔软。",
      columnCode: "table",
      tags: [{ id: 9, name: "美食与餐桌" }, { id: 10, name: "日常片段" }],
      publishedAt: "2026-03-13T04:15:00Z",
      views: 428,
      accessPolicy: "PUBLIC",
    },
    {
      slug: "walk-without-destination",
      title: "没有目的地的散步，也值得被记下来",
      summary: "沿着熟悉的街道慢慢走，留意一棵树、一面墙，以及风经过时的声音。",
      columnCode: "roaming",
      tags: [{ id: 11, name: "漫游之地" }, { id: 12, name: "自然观察" }],
      publishedAt: "2026-03-11T11:20:00Z",
      views: 376,
      accessPolicy: "PUBLIC",
    },
  ];

  const columns = [
    { code: "garden", name: "花园时光" },
    { code: "slow", name: "慢生活" },
    { code: "table", name: "美食与餐桌" },
    { code: "roaming", name: "漫游之地" },
  ];

  // 首页版式：与后端 PublicHomepageResponse 的模块顺序一致（最新发布 / 指定栏目 / 精选）。
  const homepageModules = [
    {
      type: "LATEST",
      columnCode: null,
      includeChildren: false,
      items: articles.slice(0, 3),
    },
    {
      type: "COLUMN",
      columnCode: "garden",
      includeChildren: true,
      items: articles.filter((a) => a.columnCode === "garden"),
    },
    {
      type: "FEATURED",
      columnCode: null,
      includeChildren: false,
      items: [
        Object.assign({}, articles[4], { banner: true }),
        Object.assign({}, articles[1], { banner: false }),
        Object.assign({}, articles[2], { banner: false }),
        Object.assign({}, articles[3], { banner: false }),
      ],
    },
  ];
  const homeTextArticles = articles.slice(6);

  function columnName(code) {
    const found = columns.find((c) => c.code === code);
    return found ? found.name : code;
  }

  function formatDate(iso) {
    const d = new Date(iso);
    return (
      d.getUTCFullYear() +
      " 年 " +
      (d.getUTCMonth() + 1) +
      " 月 " +
      d.getUTCDate() +
      " 日"
    );
  }

  function viewsLabel(n) {
    return n >= 1000 ? (n / 1000).toFixed(1) + "k 阅读" : n + " 阅读";
  }

  function articlePath(slug) {
    return "cms-article.html?slug=" + encodeURIComponent(slug);
  }

  function esc(value) {
    return String(value == null ? "" : value).replace(/[&<>"']/g, (c) => ({
      "&": "&amp;",
      "<": "&lt;",
      ">": "&gt;",
      '"': "&quot;",
      "'": "&#39;",
    })[c]);
  }

  function bySlug(slug) {
    return articles.find((a) => a.slug === slug);
  }

  function related(columnCode, excludeSlug) {
    return articles.filter((a) => a.columnCode === columnCode && a.slug !== excludeSlug);
  }

  function tagsOf(article) {
    return (article.tags || []).map((t) => t.name);
  }

  function coverOrPlaceholder(article) {
    return article.coverMediaUrl || photos.field;
  }

  /* 卡片渲染：首页模块、列表页共用同一形状（与后端列表项字段一致）。
     版式：固定高度小封面 + 紧凑文字块，标题/摘要各截断，避免信息拥挤。 */
  function card(article) {
    return (
      '<article class="card">' +
      '<a href="' + articlePath(article.slug) + '" class="card-cover" tabindex="-1" aria-hidden="true">' +
      '<img src="' + coverOrPlaceholder(article) + '" alt="" loading="lazy">' +
      "</a>" +
      '<div class="card-body">' +
      '<h3><a href="' + articlePath(article.slug) + '" title="' + esc(article.title) + '">' + esc(article.title) + "</a></h3>" +
      '<p class="card-summary">' + esc(article.summary) + "</p>" +
      '<p class="card-meta">' +
      '<span class="card-column">' + esc(columnName(article.columnCode)) + "</span>" +
      "<span>" + formatDate(article.publishedAt) + "</span>" +
      "<span>" + viewsLabel(article.views) + "</span>" +
      "</p>" +
      "</div>" +
      "</article>"
    );
  }

  function textCard(article) {
    return (
      '<article class="text-card">' +
      '<div class="text-card-index" aria-hidden="true">' + String(articles.indexOf(article) + 1).padStart(2, "0") + "</div>" +
      '<div class="text-card-body">' +
      '<p class="text-card-column">' + esc(columnName(article.columnCode)) + "</p>" +
      '<h3><a href="' + articlePath(article.slug) + '" title="' + esc(article.title) + '">' + esc(article.title) + "</a></h3>" +
      '<p class="text-card-summary">' + esc(article.summary) + "</p>" +
      '<p class="text-card-meta"><span>' + formatDate(article.publishedAt) + "</span><span>" + viewsLabel(article.views) + "</span></p>" +
      "</div>" +
      '<a class="text-card-arrow" href="' + articlePath(article.slug) + '" aria-label="阅读：' + esc(article.title) + '">→</a>' +
      "</article>"
    );
  }

  function rowItem(article, index) {
    return (
      '<article class="row-item">' +
      '<span class="row-index">' + String(index + 1).padStart(2, "0") + "</span>" +
      "<div>" +
      '<p class="kicker">' + esc(columnName(article.columnCode)) + "</p>" +
      '<h3><a href="' + articlePath(article.slug) + '" title="' + esc(article.title) + '">' + esc(article.title) + "</a></h3>" +
      "<p>" + esc(article.summary) + "</p>" +
      '<p class="meta" style="margin-top:8px">' +
      "<span>" + formatDate(article.publishedAt) + "</span>" +
      "<span>" + viewsLabel(article.views) + "</span>" +
      "</p>" +
      "</div>" +
      '<a class="row-thumb" href="' + articlePath(article.slug) + '" tabindex="-1" aria-hidden="true">' +
      '<img src="' + coverOrPlaceholder(article) + '" alt="" loading="lazy">' +
      "</a>" +
      "</article>"
    );
  }

  /* 顶栏与页脚在所有页面复用。 */
  function topbar(active) {
    const links = [
      ["cms-home.html", "首页"],
      ["cms-articles.html", "文章"],
      ["cms-explore.html", "探索"],
      ["cms-tags.html", "标签"],
    ];
    return (
      '<header class="topbar">' +
      '<div class="topbar-inner">' +
      '<a class="brand" href="cms-home.html"><span class="brand-mark" aria-hidden="true">✳</span>花田日和<small>静态演示</small></a>' +
      '<nav class="nav" aria-label="主导航">' +
      links
        .map(
          ([href, label]) =>
            '<a href="' + href + '"' +
            (href === active ? ' aria-current="page"' : "") +
            ">" +
            label +
            "</a>"
        )
        .join("") +
      "</nav>" +
      '<div class="top-actions">' +
      '<button class="theme-toggle" id="theme-toggle" type="button" aria-label="切换到深色主题" title="切换到深色主题" aria-pressed="false">' +
      '<svg class="theme-icon theme-icon-sun" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><circle cx="12" cy="12" r="4"></circle><path d="M12 2v2m0 16v2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42M2 12h2m16 0h2M4.93 19.07l1.42-1.42m11.3-11.3 1.42-1.42"></path></svg>' +
      '<svg class="theme-icon theme-icon-moon" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><path d="M20.4 15.2A8.5 8.5 0 0 1 8.8 3.6 8.5 8.5 0 1 0 20.4 15.2Z"></path></svg>' +
      '</button>' +
      '<a class="btn btn-ghost" href="cms-login.html">登录</a>' +
      '<button class="menu-toggle" id="menu-toggle" type="button" aria-expanded="false" aria-controls="mobile-menu" aria-label="打开导航菜单">☰</button>' +
      "</div>" +
      "</div>" +
      '<div class="mobile-menu" id="mobile-menu">' +
      links.map(([href, label]) => '<a href="' + href + '">' + label + "</a>").join("") +
      '<a href="cms-login.html">登录</a>' +
      "</div>" +
      "</header>"
    );
  }

  function footer() {
    return (
      '<footer class="site-footer">' +
      '<div class="container">' +
      '<div class="footer-inner">' +
      "<div>" +
      '<p class="brand" style="font-size:18px"><span class="brand-mark" aria-hidden="true">✳</span>花田日和</p>' +
      '<p style="font-size:13px;color:var(--fg-3);margin-top:10px">让日常多一点美好。</p>' +
      "</div>" +
      "<div>" +
      "<h4>探索</h4>" +
      "<ul>" +
      '<li><a href="cms-articles.html">文章</a></li>' +
      '<li><a href="cms-explore.html">话题</a></li>' +
      '<li><a href="cms-tags.html">标签</a></li>' +
      "</ul>" +
      "</div>" +
      "<div>" +
      "<h4>站点</h4>" +
      "<ul>" +
      "<li>关于花田</li>" +
      "<li>联系我们</li>" +
      "<li>隐私与条款</li>" +
      "</ul>" +
      "</div>" +
      "</div>" +
      '<p class="footer-note">© 2026 花田日和 · 静态界面演示，所有内容均为示例数据。</p>' +
      "</div>" +
      "</footer>"
    );
  }

  function mount() {
    const themeToggle = document.getElementById("theme-toggle");
    if (themeToggle) {
      function updateThemeToggle() {
        const isDark = document.documentElement.getAttribute("data-theme") === "dark";
        const label = isDark ? "切换到浅色主题" : "切换到深色主题";
        themeToggle.setAttribute("aria-label", label);
        themeToggle.setAttribute("title", label);
        themeToggle.setAttribute("aria-pressed", String(isDark));
      }
      updateThemeToggle();
      themeToggle.addEventListener("click", () => {
        const root = document.documentElement;
        const next = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
        root.setAttribute("data-theme", next);
        updateThemeToggle();
        try {
          localStorage.setItem("cms-demo-theme", next);
        } catch (e) {
          /* 演示站忽略存储失败 */
        }
      });
    }

    const menuToggle = document.getElementById("menu-toggle");
    const mobileMenu = document.getElementById("mobile-menu");
    if (menuToggle && mobileMenu) {
      menuToggle.addEventListener("click", () => {
        const open = !mobileMenu.classList.contains("open");
        mobileMenu.classList.toggle("open", open);
        menuToggle.setAttribute("aria-expanded", String(open));
        menuToggle.setAttribute("aria-label", open ? "关闭导航菜单" : "打开导航菜单");
      });
    }
  }

  function restoreTheme() {
    try {
      const saved = localStorage.getItem("cms-demo-theme");
      if (saved) document.documentElement.setAttribute("data-theme", saved);
    } catch (e) {
      /* 演示站忽略存储失败 */
    }
  }

  return {
    photos,
    articles,
    columns,
    homepageModules,
    homeTextArticles,
    columnName,
    formatDate,
    viewsLabel,
    articlePath,
    esc,
    bySlug,
    related,
    tagsOf,
    coverOrPlaceholder,
    card,
    textCard,
    rowItem,
    topbar,
    footer,
    mount,
    restoreTheme,
  };
})();

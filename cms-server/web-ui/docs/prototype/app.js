const articles = [
  {
    title: '城市里正在发生的七个微小变化',
    category: '城市漫游',
    summary: '从街角的共享座椅到重新开放的社区书店，细微之处正在改变我们与城市的相处方式。',
    image: './assets/images/thumb-travel-1794800697.svg',
    time: '今天 10:12',
    hot: 98,
    date: 12
  },
  {
    title: '一份适合周末的慢读清单：把时间留给真正想读的内容',
    category: '文化现场',
    summary: '不必追求读完更多。选几篇有意思的文章，留一个不赶时间的下午，就是很好的休息。',
    image: './assets/images/thumb-culture-1794800697.svg',
    time: '今天 09:45',
    hot: 92,
    date: 11
  },
  {
    title: '当工具越来越懂我们，如何保持自己的判断',
    category: '科技观察',
    summary: '智能建议正在进入日常决策。便利之外，我们仍然需要理解工具为何给出这样的答案。',
    image: './assets/images/thumb-tech-1794800697.svg',
    time: '昨天 20:30',
    hot: 89,
    date: 10
  },
  {
    title: '把周末还给生活：一次不安排行程的两天',
    category: '生活方式',
    summary: '不打卡、不赶路，只沿着熟悉的街道散步，也许会发现附近一直被忽略的风景。',
    image: './assets/images/thumb-life-1794800697.svg',
    time: '昨天 18:20',
    hot: 86,
    date: 9
  },
  {
    title: '一间社区书店，如何成为街区的客厅',
    category: '文化现场',
    summary: '书籍只是开始。读书会、展览和邻里交流，让小小的空间承载起更多公共生活。',
    image: './assets/images/thumb-culture-1794800697.svg',
    time: '11 月 14 日',
    hot: 77,
    date: 8
  },
  {
    title: '给数字生活留一处空白：减少通知后的两周',
    category: '科技观察',
    summary: '关闭大部分非必要提醒之后，注意力并没有立刻变好，但一些更真实的变化慢慢出现。',
    image: './assets/images/thumb-tech-1794800697.svg',
    time: '11 月 13 日',
    hot: 74,
    date: 7
  },
  {
    title: '给注意力一个安静的位置：三分钟开始一次深度阅读',
    category: '生活方式',
    summary: '从放下手机到进入状态，用三个小步骤重新找回专注感，让阅读重新变得轻盈。',
    image: './assets/images/slide-focus-1794800750.svg',
    time: '11 月 12 日',
    hot: 72,
    date: 6
  },
  {
    title: '在熟悉街道发现新细节：一次两小时的无目的散步',
    category: '城市漫游',
    summary: '不设目的地，只跟着光线和声音走，城市会给出一些平时不会留意的答案。',
    image: './assets/images/slide-city-1794800750.svg',
    time: '11 月 11 日',
    hot: 70,
    date: 5
  },
  {
    title: '把留白写进日程：让周末真正休息的四个原则',
    category: '生活方式',
    summary: '少安排一件事，多留出一段时间。休息也可以被认真设计，而不是被填满。',
    image: './assets/images/slide-weekend-1794800750.svg',
    time: '11 月 10 日',
    hot: 68,
    date: 4
  },
  {
    title: '普通人的生活切片：三位读者的阅读故事',
    category: '文化现场',
    summary: '有人在通勤路上读完了第一本书，有人把读书会开进了社区厨房。',
    image: './assets/images/thumb-people-1794800750.svg',
    time: '11 月 9 日',
    hot: 65,
    date: 3
  },
  {
    title: '好看也好用：日常物品里的设计巧思',
    category: '科技观察',
    summary: '一把顺手的椅子、一盏不刺眼的台灯，好设计往往藏在使用体验的细节里。',
    image: './assets/images/thumb-design-1794800750.svg',
    time: '11 月 8 日',
    hot: 63,
    date: 2
  },
  {
    title: '阅读笔记：记下那些值得回头看的句子',
    category: '文化现场',
    summary: '写笔记不是为了记住全部，而是给未来的自己留下一把重新进入文章的钥匙。',
    image: './assets/images/thumb-note-1794800750.svg',
    time: '11 月 7 日',
    hot: 60,
    date: 1
  }
];

articles.forEach((item, index) => { item.id = `a${index + 1}`; });

const extraArticles = [
  { id: 'hero', title: '把日常过成值得记录的故事：城市里的慢阅读', category: '生活方式', summary: '在快节奏的信息流里，重新找回专注读完一篇文章的快乐。', image: './assets/images/hero-featured-1794800697.svg', time: '今天 09:30', readTime: 8, tags: ['慢生活', '阅读方法', '城市观察'], hot: 96, date: 12 },
  { id: 'slide1', title: '给注意力一个安静的位置：三分钟开始一次深度阅读', category: '生活方式', summary: '从放下手机到进入状态，用三个小步骤重新找回专注感，让阅读重新变得轻盈。', image: './assets/images/slide-focus-1794800750.svg', time: '11 月 12 日', readTime: 6, tags: ['阅读方法', '专注力', '慢生活'], hot: 72, date: 6 },
  { id: 'slide2', title: '在熟悉街道发现新细节：一次两小时的无目的散步', category: '城市漫游', summary: '不设目的地，只跟着光线和声音走，城市会给出一些平时不会留意的答案。', image: './assets/images/slide-city-1794800750.svg', time: '11 月 11 日', readTime: 7, tags: ['城市漫游', '散步', '附近'], hot: 70, date: 5 },
  { id: 'slide3', title: '把留白写进日程：让周末真正休息的四个原则', category: '生活方式', summary: '少安排一件事，多留出一段时间。休息也可以被认真设计，而不是被填满。', image: './assets/images/slide-weekend-1794800750.svg', time: '11 月 10 日', readTime: 5, tags: ['生活方式', '周末', '留白'], hot: 68, date: 4 },
  { id: 'slide4', title: '让工具退回工具的位置：一份轻量数字生活清单', category: '科技观察', summary: '从通知设置开始，减少被打断的时刻，把注意力留给自己。', image: './assets/images/slide-tech-1794800750.svg', time: '11 月 9 日', readTime: 8, tags: ['数字生活', '工具', '注意力'], hot: 66, date: 3 }
];

const allArticles = [...articles, ...extraArticles];
const THEME_KEY = 'zhijian-theme';
const ACCOUNT_KEY = 'zhijian-account';
const SUBSCRIBE_KEY = 'zhijian-subscribe';

const authors = [
  { id: 'lin', name: '林见', role: '城市与生活方式编辑', initials: '林', tone: 'coral', bio: '长期观察城市里的微小变化，喜欢把散步、街角和日常选择写进文章。相信好的内容应该帮人重新看见附近。', focus: ['城市漫游', '生活方式'], joined: '2023 年', baseFollowers: 1280 },
  { id: 'zhou', name: '周予', role: '文化现场作者', initials: '周', tone: 'amber', bio: '关注书店、展览与普通人的阅读故事。写作文风温和，习惯从具体的人和地方讲起。', focus: ['文化现场', '阅读方法'], joined: '2022 年', baseFollowers: 964 },
  { id: 'chen', name: '陈默', role: '科技观察作者', initials: '陈', tone: 'blue', bio: '研究数字工具如何影响注意力和判断力。更关心工具与人的距离，而不是新功能本身。', focus: ['科技观察', '数字生活'], joined: '2024 年', baseFollowers: 842 },
  { id: 'shen', name: '沈知', role: '阅读与笔记编辑', initials: '沈', tone: 'green', bio: '负责阅读方法、慢生活与专题策划。喜欢把复杂议题整理成可以马上尝试的小步骤。', focus: ['阅读方法', '慢生活'], joined: '2023 年', baseFollowers: 1106 }
];

const authorAssignments = {
  a1: 'lin', a2: 'shen', a3: 'chen', a4: 'lin', a5: 'zhou', a6: 'chen',
  a7: 'shen', a8: 'lin', a9: 'shen', a10: 'zhou', a11: 'chen', a12: 'shen',
  hero: 'shen', slide1: 'shen', slide2: 'lin', slide3: 'shen', slide4: 'chen'
};

const defaultTags = {
  '城市漫游': ['城市观察', '散步', '附近'],
  '文化现场': ['读者故事', '书店', '阅读现场'],
  '科技观察': ['数字生活', '工具', '注意力'],
  '生活方式': ['慢生活', '周末', '留白']
};

function findAuthor(id) {
  return authors.find(author => author.id === id) || authors[0];
}

allArticles.forEach((item, index) => {
  item.authorId = authorAssignments[item.id] || 'shen';
  item.author = findAuthor(item.authorId).name;
  item.readTime = item.readTime || 5 + (index % 4);
  if (!item.tags || !item.tags.length) item.tags = [...(defaultTags[item.category] || ['知间精选'])];
  const day = item.date || 1;
  let year = 2026, month = 11, dom = day;
  if (day >= 10) { year = 2026; month = 11; dom = day; }
  else if (day >= 7) { year = 2026; month = 10; dom = day; }
  else if (day >= 4) { year = 2026; month = 9; dom = day; }
  else if (day >= 2) { year = 2026; month = 8; dom = day; }
  else { year = 2025; month = 12; dom = 15; }
  item.publishedAt = `${year}-${String(month).padStart(2, '0')}-${String(dom).padStart(2, '0')}`;
  item.year = year;
  item.monthKey = `${year}-${String(month).padStart(2, '0')}`;
});

const defaultAccount = {
  name: '知间读者',
  email: 'reader@example.com',
  bio: '喜欢在通勤和睡前读一点内容，正在练习把注意力留给真正感兴趣的事。',
  favorites: ['a2', 'a7'],
  history: ['a1', 'a3', 'a5'],
  followedAuthors: ['lin']
};

function loadAccount() {
  try {
    const stored = JSON.parse(localStorage.getItem(ACCOUNT_KEY) || 'null');
    if (!stored || typeof stored !== 'object') return { ...defaultAccount };
    return {
      ...defaultAccount,
      ...stored,
      favorites: Array.isArray(stored.favorites) ? stored.favorites : [...defaultAccount.favorites],
      history: Array.isArray(stored.history) ? stored.history : [...defaultAccount.history],
      followedAuthors: Array.isArray(stored.followedAuthors) ? stored.followedAuthors : [...defaultAccount.followedAuthors]
    };
  } catch (error) {
    return { ...defaultAccount };
  }
}

const defaultSubscribe = {
  email: '',
  frequency: 'weekly',
  topics: ['文化现场', '生活方式'],
  active: false,
  confirmedAt: ''
};

function loadSubscribe() {
  try {
    const stored = JSON.parse(localStorage.getItem(SUBSCRIBE_KEY) || 'null');
    if (!stored || typeof stored !== 'object') return { ...defaultSubscribe, topics: [...defaultSubscribe.topics] };
    return {
      ...defaultSubscribe,
      ...stored,
      topics: Array.isArray(stored.topics) ? stored.topics : [...defaultSubscribe.topics]
    };
  } catch (error) {
    return { ...defaultSubscribe, topics: [...defaultSubscribe.topics] };
  }
}

function saveSubscribe() {
  try { localStorage.setItem(SUBSCRIBE_KEY, JSON.stringify(state.subscribe)); } catch (error) { /* 隐私模式下忽略存储失败 */ }
}

const state = {
  route: 'home',
  currentArticleId: 'a1',
  legalDoc: 'terms',
  search: { query: '', filter: 'all', sort: 'new', page: 1, pageSize: 3 },
  tag: { tag: '慢生活', sort: 'new', page: 1, pageSize: 3, view: 'grid' },
  author: { id: 'lin', sort: 'new', page: 1, pageSize: 3, view: 'grid' },
  archive: { year: 'all', sort: 'new', page: 1, pageSize: 6 },
  subscribe: loadSubscribe(),
  account: loadAccount(),
  accountTab: 'profile',
  view: 'grid',
  filter: 'all',
  sort: 'new',
  page: 1,
  pageSize: 3,
  themePref: 'system',
  carouselIndex: 0,
  noticeTimer: null
};

const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

function tagClass(category) {
  return { '科技观察': 'tag-blue', '文化现场': 'tag-amber', '生活方式': 'tag-green', '城市漫游': 'tag-coral' }[category] || 'tag-coral';
}

function avatarClass(id) {
  const author = findAuthor(id);
  return `avatar-${author.tone}`;
}

function articleMarkup(item) {
  const author = findAuthor(item.authorId);
  return `<article class="article-item">
    <img class="article-thumb" src="${item.image}" alt="${item.title}的配图" loading="lazy">
    <div class="article-body">
      <span class="tag ${tagClass(item.category)}">${item.category}</span>
      <h3><a href="#article/${encodeURIComponent(item.id)}" data-article-id="${item.id}">${item.title}</a></h3>
      <p class="article-summary">${item.summary}</p>
      <span class="meta">${item.time} · ${item.readTime} 分钟阅读 · <a href="#author/${author.id}" data-author-id="${author.id}">${author.name}</a></span>
    </div>
  </article>`;
}

function saveAccount() {
  try { localStorage.setItem(ACCOUNT_KEY, JSON.stringify(state.account)); } catch (error) { /* 隐私模式下忽略存储失败 */ }
}

function toggleListItem(key, value) {
  const list = state.account[key];
  const index = list.indexOf(value);
  if (index >= 0) list.splice(index, 1);
  else list.unshift(value);
  saveAccount();
  return index < 0;
}

function findArticle(id) {
  return allArticles.find(item => item.id === id) || articles[0];
}

function buildArticleSections(item) {
  return [
    {
      heading: '从一个小变化开始',
      paragraphs: [
        `${item.summary} 这不是一个宏大的计划，而是从日常里一个很小的时刻开始：留十分钟，关掉提醒，把注意力交还给眼前的内容。`,
        '我们在编辑这篇内容时，收到过不少读者的反馈。有人把它用在通勤路上，有人把它放在睡前的半小时。共同点是，他们都先放慢了一点。'
      ]
    },
    {
      heading: '为什么这件事值得认真对待',
      paragraphs: [
        '信息流越顺畅，越容易让人忘记自己真正想看的是什么。把节奏拿回自己手里，并不意味着拒绝工具，而是重新决定工具与生活之间的距离。',
        `围绕「${item.category}」，我们整理了几位普通人的做法：有人固定每周留出一个不安排事项的下午，有人把收藏夹当作下一次阅读的起点。方法很轻，但坚持下来会带来可见的变化。`
      ]
    },
    {
      heading: '可以马上尝试的三件事',
      paragraphs: [
        '第一，给阅读设置一个明确的结束条件，比如读完一篇就停；第二，把想读的内容放进同一个入口，减少来回寻找的成本；第三，读完后用一句话记下最打动你的地方。',
        '这些做法不需要额外设备，也不依赖复杂的计划。你只需要决定，今天愿意把哪一段时间留给自己。'
      ]
    }
  ];
}

function getFilteredArticles() {
  const filtered = articles.filter(item => state.filter === 'all' || item.category === state.filter);
  return [...filtered].sort((a, b) => state.sort === 'hot' ? b.hot - a.hot : b.date - a.date);
}

function getPageNumbers(current, total) {
  if (total <= 5) return Array.from({ length: total }, (_, index) => index + 1);
  const candidates = new Set([1, total, current - 1, current, current + 1].filter(page => page >= 1 && page <= total));
  const sorted = [...candidates].sort((a, b) => a - b);
  const result = [];
  let previous = 0;
  sorted.forEach(page => {
    if (previous && page - previous > 1) result.push('ellipsis');
    result.push(page);
    previous = page;
  });
  return result;
}

function renderPagination(total) {
  const totalPages = Math.max(1, Math.ceil(total / state.pageSize));
  state.page = Math.min(Math.max(1, state.page), totalPages);
  const start = (state.page - 1) * state.pageSize;
  const end = Math.min(start + state.pageSize, total);
  const buttons = getPageNumbers(state.page, totalPages).map(item => {
    if (item === 'ellipsis') return '<span class="page-ellipsis" aria-hidden="true">…</span>';
    const current = item === state.page;
    return `<button class="page-number${current ? ' is-current' : ''}" type="button" data-go-page="${item}"${current ? ' aria-current="page"' : ''}>${item}</button>`;
  }).join('');
  const markup = `<button class="button button-secondary button-small" type="button" data-page-dir="-1"${state.page === 1 ? ' disabled' : ''}>上一页</button>
    ${buttons}
    <button class="button button-secondary button-small" type="button" data-page-dir="1"${state.page === totalPages ? ' disabled' : ''}>下一页</button>`;
  $$('[data-pagination]').forEach(container => { container.innerHTML = markup; });
  $$('[data-pagination-status]').forEach(node => {
    node.textContent = total ? `第 ${start + 1}–${end} 条，共 ${total} 条` : '共 0 条，请调整筛选条件';
  });
  $$('[data-page-size]').forEach(select => { select.value = String(state.pageSize); });
}

function renderArticleLists() {
  const allItems = getFilteredArticles();
  const start = (state.page - 1) * state.pageSize;
  const pageItems = allItems.slice(start, start + state.pageSize);
  $$('[data-article-list]').forEach(list => {
    list.classList.toggle('is-text', state.view === 'text');
    list.innerHTML = pageItems.length
      ? pageItems.map(articleMarkup).join('')
      : '<div class="empty-state"><strong>这个筛选下暂时没有文章</strong><span>试试选择其他栏目，或重新筛选内容。</span></div>';
  });
  const note = $('#resultNote');
  if (note) note.textContent = state.filter === 'all' ? '展示全部分类文章' : `已筛选：${state.filter}`;
  renderPagination(allItems.length);
}

function renderAll() {
  renderArticleLists();
  syncControls();
}

function syncControls() {
  $$('.view-btn').forEach(button => {
    const active = button.dataset.view === state.view;
    button.classList.toggle('is-active', active);
    button.setAttribute('aria-pressed', String(active));
  });
  $$('.filter-chip, .category-tab').forEach(button => {
    const active = button.dataset.filter === state.filter;
    button.classList.toggle('is-active', active);
    if (button.classList.contains('category-tab')) button.setAttribute('aria-pressed', String(active));
  });
  const sortHome = $('#sortSelect');
  const sortCategory = $('#categorySort');
  if (sortHome) sortHome.value = state.sort;
  if (sortCategory) sortCategory.value = state.sort;
}

function showNotice(message) {
  const notice = $('#notice');
  notice.textContent = message;
  notice.hidden = false;
  clearTimeout(state.noticeTimer);
  state.noticeTimer = setTimeout(() => { notice.hidden = true; }, 2600);
}

function safeDecode(value) {
  try { return decodeURIComponent(value || ''); } catch (error) { return ''; }
}

function setRoute(route, updateHash = false, detail = '', anchor = '') {
  const valid = ['home', 'columns', 'category', 'login', 'register', 'article', 'search', 'legal', 'notfound', 'forgot', 'tag', 'author', 'about', 'contact', 'account', 'archive', 'subscribe', 'sitemap'];
  if (!valid.includes(route)) route = 'notfound';
  state.route = route;
  if (route === 'article') renderArticleDetail(detail || state.currentArticleId);
  if (route === 'search') renderSearchResults();
  if (route === 'legal') setLegalDoc(state.legalDoc);
  if (route === 'tag') setTag(detail || state.tag.tag);
  if (route === 'author') setAuthor(detail || state.author.id);
  if (route === 'account') renderAccount();
  if (route === 'archive') setArchiveYear(detail || state.archive.year);
  if (route === 'subscribe') renderSubscribePage();
  if (route === 'sitemap') renderSitemapPage();
  $$('.page').forEach(page => { page.hidden = page.dataset.page !== route; });
  $$('[data-route]').forEach(link => {
    if (link.parentElement?.classList.contains('desktop-nav')) {
      link.classList.toggle('is-active', link.dataset.route === route);
    }
  });
  closePanels();
  let hash = `#${route}`;
  if (route === 'article') hash = `#article/${encodeURIComponent(state.currentArticleId)}`;
  if (route === 'tag') hash = `#tag/${encodeURIComponent(state.tag.tag)}`;
  if (route === 'author') hash = `#author/${encodeURIComponent(state.author.id)}`;
  if (route === 'archive' && state.archive.year !== 'all') hash = `#archive/${state.archive.year}`;
  if (updateHash && location.hash !== hash) history.pushState(null, '', hash);
  // 有章节锚点时滚动到对应 section，否则回到页面顶部（避免锚点路由被重置到顶部）
  const anchorEl = anchor ? $(`#${anchor}`) : null;
  if (anchorEl) anchorEl.scrollIntoView({ behavior: 'auto', block: 'start' });
  else window.scrollTo({ top: 0, behavior: 'auto' });
}

function routeFromHash() {
  const path = location.hash.replace(/^#/, '');
  if (!path) return { route: 'home' };
  // 文章内目录锚点（如 #section-2）：留在当前文章并滚动到对应章节，避免被判为 404
  if (/^section-\d+$/.test(path)) {
    return { route: 'article', detail: state.currentArticleId, anchor: path };
  }
  const [route, rawId] = path.split('/');
  const detail = safeDecode(rawId);
  const known = ['home', 'columns', 'category', 'login', 'register', 'search', 'legal', 'notfound', 'forgot', 'about', 'contact', 'account', 'subscribe', 'sitemap'];
  if (route === 'article') {
    if (!detail) return { route: 'article', detail: state.currentArticleId };
    return allArticles.some(item => item.id === detail) ? { route: 'article', detail } : { route: 'notfound' };
  }
  if (route === 'tag') {
    if (!detail) return { route: 'tag' };
    return allTags().includes(detail) ? { route: 'tag', detail } : { route: 'notfound' };
  }
  if (route === 'author') {
    if (!detail) return { route: 'author' };
    return authors.some(author => author.id === detail) ? { route: 'author', detail } : { route: 'notfound' };
  }
  if (route === 'archive') {
    if (!detail) return { route: 'archive' };
    return archiveYears().includes(Number(detail)) ? { route: 'archive', detail } : { route: 'notfound' };
  }
  return { route: known.includes(route) ? route : 'notfound' };
}

function closePanels() {
  const menu = $('#mobileNav');
  const search = $('#searchPanel');
  menu.hidden = true;
  search.hidden = true;
  $('#menuToggle').setAttribute('aria-expanded', 'false');
  $('#searchToggle').setAttribute('aria-expanded', 'false');
}

function initTheme() {
  const media = window.matchMedia('(prefers-color-scheme: dark)');
  const stored = (() => {
    try { return localStorage.getItem(THEME_KEY); } catch (error) { return null; }
  })();
  const initial = ['system', 'light', 'dark'].includes(stored) ? stored : 'system';

  function applyTheme(preference, persist = false) {
    const pref = ['system', 'light', 'dark'].includes(preference) ? preference : 'system';
    state.themePref = pref;
    if (persist) {
      try { localStorage.setItem(THEME_KEY, pref); } catch (error) { /* 隐私模式下忽略存储失败 */ }
    }
    const resolved = pref === 'system' ? (media.matches ? 'dark' : 'light') : pref;
    document.documentElement.dataset.themePref = pref;
    document.documentElement.dataset.themeResolved = resolved;
    const meta = $('meta[name="theme-color"]');
    if (meta) meta.content = resolved === 'dark' ? '#151917' : '#fcfbf8';
    $$('[data-theme-choice]').forEach(button => {
      button.setAttribute('aria-pressed', String(button.dataset.themeChoice === pref));
    });
    const toggle = $('#themeToggle');
    if (toggle) {
      toggle.setAttribute('aria-checked', String(resolved === 'dark'));
      toggle.setAttribute('aria-label', resolved === 'dark' ? '深色模式：已开启，点击切换为浅色模式' : '深色模式：已关闭，点击切换为深色模式');
    }
    const mobileLabel = $('#mobileThemeLabel');
    if (mobileLabel) mobileLabel.textContent = resolved === 'dark' ? '深色模式' : '浅色模式';
    const prefNote = $('#prefThemeNote');
    const prefLabels = { system: '跟随系统', light: '浅色模式', dark: '深色模式' };
    if (prefNote) prefNote.textContent = `当前显示偏好：${prefLabels[pref] || prefLabels.system}`;
  }

  applyTheme(initial);

  const handleSystemChange = () => { if (state.themePref === 'system') applyTheme('system'); };
  if (media.addEventListener) media.addEventListener('change', handleSystemChange);
  else if (media.addListener) media.addListener(handleSystemChange);

  $('#themeToggle').addEventListener('click', () => {
    const next = document.documentElement.dataset.themeResolved === 'dark' ? 'light' : 'dark';
    applyTheme(next, true);
    showNotice(next === 'dark' ? '已切换为深色模式' : '已切换为浅色模式');
  });

  $$('[data-theme-choice]').forEach(button => button.addEventListener('click', () => {
    applyTheme(button.dataset.themeChoice, true);
    const label = { system: '跟随系统', light: '浅色模式', dark: '深色模式' }[button.dataset.themeChoice];
    showNotice(`显示主题已切换为${label}`);
  }));
}

function initCarousel() {
  const carousel = $('#featureCarousel');
  const slides = $$('.carousel-slide', carousel);
  const dots = $$('.carousel-dot', carousel);
  const counter = $('#carouselCounter');
  const playButton = $('#carouselPlay');
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  let timer = null;
  let userPaused = false;
  let hoverPaused = false;

  function showSlide(index) {
    state.carouselIndex = (index + slides.length) % slides.length;
    slides.forEach((slide, slideIndex) => {
      const active = slideIndex === state.carouselIndex;
      slide.hidden = !active;
      slide.classList.toggle('is-active', active);
    });
    dots.forEach((dot, dotIndex) => {
      const active = dotIndex === state.carouselIndex;
      dot.classList.toggle('is-active', active);
      if (active) dot.setAttribute('aria-current', 'true');
      else dot.removeAttribute('aria-current');
    });
    if (counter) counter.textContent = `${state.carouselIndex + 1} / ${slides.length}`;
  }

  function stopTimer() {
    if (timer) { clearInterval(timer); timer = null; }
  }

  function startTimer() {
    stopTimer();
    if (userPaused || hoverPaused || reducedMotion.matches || document.hidden) return;
    timer = setInterval(() => showSlide(state.carouselIndex + 1), 5000);
  }

  function syncPlayButton() {
    playButton.textContent = userPaused ? '继续播放' : '暂停播放';
    playButton.setAttribute('aria-label', userPaused ? '继续自动播放' : '暂停自动播放');
    playButton.setAttribute('aria-pressed', String(userPaused));
  }

  $$('[data-carousel-dir]', carousel).forEach(button => button.addEventListener('click', () => {
    showSlide(state.carouselIndex + Number(button.dataset.carouselDir));
    startTimer();
  }));
  dots.forEach(dot => dot.addEventListener('click', () => {
    showSlide(Number(dot.dataset.carouselIndex));
    startTimer();
  }));

  playButton.addEventListener('click', () => {
    userPaused = !userPaused;
    syncPlayButton();
    if (userPaused) stopTimer(); else startTimer();
  });

  carousel.addEventListener('mouseenter', () => { hoverPaused = true; stopTimer(); });
  carousel.addEventListener('mouseleave', () => { hoverPaused = false; startTimer(); });
  carousel.addEventListener('focusin', () => { hoverPaused = true; stopTimer(); });
  carousel.addEventListener('focusout', event => {
    if (!carousel.contains(event.relatedTarget)) { hoverPaused = false; startTimer(); }
  });
  carousel.addEventListener('keydown', event => {
    if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') {
      event.preventDefault();
      showSlide(state.carouselIndex + (event.key === 'ArrowRight' ? 1 : -1));
      startTimer();
    }
  });
  document.addEventListener('visibilitychange', () => { if (document.hidden) stopTimer(); else startTimer(); });
  reducedMotion.addEventListener?.('change', () => { if (reducedMotion.matches) stopTimer(); else startTimer(); });

  showSlide(0);
  syncPlayButton();
  startTimer();
}

function renderArticleDetail(id) {
  const item = findArticle(id);
  const author = findAuthor(item.authorId);
  state.currentArticleId = item.id;
  const sections = buildArticleSections(item);
  const tag = $('#articleTag');
  tag.className = `tag ${tagClass(item.category)}`;
  tag.textContent = item.category;
  $('#articleBreadcrumbCategory').textContent = item.category;
  $('#articleTitle').textContent = item.title;
  $('#articleSummary').textContent = item.summary;
  $('#articleAuthor').innerHTML = `<a href="#author/${author.id}" data-author-id="${author.id}">${author.name}</a>`;
  $('#articleAvatar').className = `author-avatar ${avatarClass(author.id)}`;
  $('#articleAvatar').textContent = author.initials;
  $('#articleMeta').textContent = `${item.category} · ${item.time} · ${item.readTime} 分钟阅读`;
  const cover = $('#articleCover');
  cover.src = item.image;
  cover.alt = `${item.title}的封面插画`;
  $('#articleBody').innerHTML = sections.map((section, index) => `
    <section id="section-${index + 1}"><h2>${section.heading}</h2>${section.paragraphs.map(paragraph => `<p>${paragraph}</p>`).join('')}</section>
  `).join('');
  $('#articleToc').innerHTML = sections.map((section, index) => `<li><a href="#section-${index + 1}">${section.heading}</a></li>`).join('');
  $('#articleTags').innerHTML = item.tags.map(label => `<a class="tag ${tagClass(label === item.category ? label : '生活方式')}" href="#tag/${encodeURIComponent(label)}" data-tag="${label}">#${label}</a>`).join('');
  $('#likeCount').textContent = '0';
  const saveButton = $('[data-article-action="save"]');
  if (saveButton) saveButton.textContent = state.account.favorites.includes(item.id) ? '已收藏' : '收藏';
  const related = allArticles.filter(article => article.category === item.category && article.id !== item.id).slice(0, 3);
  const sameAuthor = allArticles.filter(article => article.authorId === item.authorId && article.id !== item.id).slice(0, 3);
  const fallback = allArticles.filter(article => article.id !== item.id).slice(0, 3);
  const relatedItems = related.length ? related : (sameAuthor.length ? sameAuthor : fallback);
  $('#relatedList').innerHTML = relatedItems.map(articleMarkup).join('');

  state.account.history = [item.id, ...state.account.history.filter(entry => entry !== item.id)].slice(0, 12);
  saveAccount();

  // 目录交互：窄屏默认折叠为细栏，桌面默认展开
  const tocCard = $('#articleTocCard');
  if (tocCard) tocCard.open = !window.matchMedia('(max-width: 1020px)').matches;
}

function getSearchResults() {
  const query = state.search.query.trim().toLowerCase();
  if (!query) return [];
  const matched = allArticles.filter(item => {
    const haystack = `${item.title} ${item.summary} ${item.category} ${(item.tags || []).join(' ')}`.toLowerCase();
    return haystack.includes(query);
  });
  const filtered = matched.filter(item => state.search.filter === 'all' || item.category === state.search.filter);
  return [...filtered].sort((a, b) => state.search.sort === 'hot' ? b.hot - a.hot : b.date - a.date);
}

function renderSearchResults() {
  const items = getSearchResults();
  const search = state.search;
  const totalPages = Math.max(1, Math.ceil(items.length / search.pageSize));
  search.page = Math.min(Math.max(1, search.page), totalPages);
  const start = (search.page - 1) * search.pageSize;
  const pageItems = items.slice(start, start + search.pageSize);
  $('#searchKeyword').textContent = search.query;
  $('#searchTotal').textContent = String(items.length);
  $('#searchInlineInput').value = search.query;
  $('#searchResultsList').innerHTML = pageItems.length
    ? pageItems.map(articleMarkup).join('')
    : '<div class="empty-state"><strong>没有找到匹配的内容</strong><span>试试更简短的关键词，或换一个分类筛选。</span></div>';
  $('#searchStatus').textContent = items.length ? `第 ${start + 1}–${Math.min(start + search.pageSize, items.length)} 条，共 ${items.length} 条` : '共 0 条结果';
  const numbers = getPageNumbers(search.page, totalPages).map(value => {
    if (value === 'ellipsis') return '<span class="page-ellipsis" aria-hidden="true">…</span>';
    const current = value === search.page;
    return `<button class="page-number${current ? ' is-current' : ''}" type="button" data-search-page="${value}"${current ? ' aria-current="page"' : ''}>${value}</button>`;
  }).join('');
  $('#searchPagination').innerHTML = `<button class="button button-secondary button-small" type="button" data-search-dir="-1"${search.page === 1 ? ' disabled' : ''}>上一页</button>${numbers}<button class="button button-secondary button-small" type="button" data-search-dir="1"${search.page === totalPages ? ' disabled' : ''}>下一页</button>`;
  $('#searchSort').value = search.sort;
  $('#searchPageSize').value = String(search.pageSize);
  $$('[data-search-filter]').forEach(button => {
    const active = button.dataset.searchFilter === search.filter;
    button.classList.toggle('is-active', active);
    button.setAttribute('aria-pressed', String(active));
  });
}

function submitSearch(rawQuery) {
  const query = (rawQuery || '').trim();
  if (!query) { showNotice('请输入要搜索的关键词'); return; }
  state.search.query = query;
  state.search.page = 1;
  $('#searchInput').value = query;
  renderSearchResults();
  setRoute('search', true);
}

function allTags() {
  const counts = new Map();
  allArticles.forEach(item => item.tags.forEach(label => counts.set(label, (counts.get(label) || 0) + 1)));
  return [...counts.entries()]
    .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0], 'zh-CN'))
    .map(entry => entry[0]);
}

function tagCount(label) {
  return allArticles.filter(item => item.tags.includes(label)).length;
}

function tagDescription(label) {
  return {
    '慢生活': '把节奏放慢一点，重新安排阅读、休息与城市生活的内容集合。',
    '阅读方法': '从进入状态到做笔记，帮你把阅读变成一种稳定而轻松的习惯。',
    '留白': '关于日程、周末与注意力留白的内容，提醒生活不必总被填满。',
    '城市观察': '从街道、社区和店铺出发，记录城市里正在发生的小变化。',
    '散步': '用步行重新认识附近，发现那些平时容易忽略的细节。',
    '附近': '关于社区、街区与日常半径的内容，找回与生活环境的连接。',
    '数字生活': '在工具越来越懂我们的时代，重新讨论便利、边界与选择。',
    '注意力': '关于通知、专注和判断力的方法与观察。',
    '工具': '从具体工具出发，讨论设计、效率与真实使用体验。',
    '读者故事': '普通人的阅读经历，以及书本如何进入具体生活。',
    '书店': '社区书店、阅读空间和它们承载的公共生活。',
    '阅读现场': '展览、读书会和城市文化现场的一线记录。',
    '周末': '给周末一点计划，也给计划之外留出余地。'
  }[label] || `围绕「${label}」展开的文章集合，来自不同栏目与作者的持续记录。`;
}

function sortArticles(items, order) {
  return [...items].sort((a, b) => order === 'hot' ? b.hot - a.hot : b.date - a.date);
}

function getTagArticles() {
  return sortArticles(allArticles.filter(item => item.tags.includes(state.tag.tag)), state.tag.sort);
}

function getAuthorArticles(id) {
  return sortArticles(allArticles.filter(item => item.authorId === id), state.author.sort);
}

function renderPagedArticles({ items, list, status, pagination, page, pageSize, prefix, view, emptyTitle, emptyText, renderItems }) {
  const totalPages = Math.max(1, Math.ceil(items.length / pageSize));
  const currentPage = Math.min(Math.max(1, page), totalPages);
  const start = (currentPage - 1) * pageSize;
  const pageItems = items.slice(start, start + pageSize);
  list.classList.toggle('is-text', view === 'text');
  list.innerHTML = pageItems.length
    ? (typeof renderItems === 'function' ? renderItems(pageItems) : pageItems.map(articleMarkup).join(''))
    : `<div class="empty-state"><strong>${emptyTitle}</strong><span>${emptyText}</span></div>`;
  status.textContent = items.length
    ? `第 ${start + 1}–${Math.min(start + pageSize, items.length)} 条，共 ${items.length} 条`
    : '共 0 条结果';
  const numbers = getPageNumbers(currentPage, totalPages).map(value => {
    if (value === 'ellipsis') return '<span class="page-ellipsis" aria-hidden="true">…</span>';
    const active = value === currentPage;
    return `<button class="page-number${active ? ' is-current' : ''}" type="button" data-${prefix}-page="${value}"${active ? ' aria-current="page"' : ''}>${value}</button>`;
  }).join('');
  pagination.innerHTML = `<button class="button button-secondary button-small" type="button" data-${prefix}-dir="-1"${currentPage === 1 ? ' disabled' : ''}>上一页</button>${numbers}<button class="button button-secondary button-small" type="button" data-${prefix}-dir="1"${currentPage === totalPages ? ' disabled' : ''}>下一页</button>`;
  return currentPage;
}

function setTag(label) {
  const tags = allTags();
  const next = tags.includes(label) ? label : (tags[0] || '慢生活');
  state.tag.tag = next;
  state.tag.page = 1;
  renderTagPage();
}

function renderTagPage() {
  const tags = allTags();
  if (!tags.length) return;
  if (!tags.includes(state.tag.tag)) state.tag.tag = tags[0];
  const items = getTagArticles();
  $('#tagTitle').textContent = state.tag.tag;
  $('#tagCount').textContent = `${items.length} 篇文章`;
  $('#tagDescription').textContent = tagDescription(state.tag.tag);
  $('#tagCloud').innerHTML = tags.map(label => {
    const active = label === state.tag.tag;
    return `<button class="tag-cloud-btn${active ? ' is-active' : ''}" type="button" data-tag-select="${label}" aria-pressed="${active}">${label}<small>${tagCount(label)}</small></button>`;
  }).join('');
  state.tag.page = renderPagedArticles({
    items,
    list: $('#tagArticleList'),
    status: $('#tagStatus'),
    pagination: $('#tagPagination'),
    page: state.tag.page,
    pageSize: state.tag.pageSize,
    prefix: 'tag',
    view: state.tag.view,
    emptyTitle: '这个标签下暂时没有文章',
    emptyText: '换一个标签，或从首页继续浏览。'
  });
  $('#tagSort').value = state.tag.sort;
  $('#tagPageSize').value = String(state.tag.pageSize);
  $$('[data-tag-view]').forEach(button => {
    const active = button.dataset.tagView === state.tag.view;
    button.classList.toggle('is-active', active);
    button.setAttribute('aria-pressed', String(active));
  });
}

function setAuthor(id) {
  const next = authors.some(author => author.id === id) ? id : authors[0].id;
  state.author.id = next;
  state.author.page = 1;
  renderAuthorPage();
}

function renderAuthorPage() {
  const author = findAuthor(state.author.id);
  const items = getAuthorArticles(author.id);
  const followed = state.account.followedAuthors.includes(author.id);
  $('#authorName').textContent = author.name;
  $('#authorRole').textContent = author.role;
  $('#authorBio').textContent = author.bio;
  $('#authorLargeAvatar').className = `author-avatar author-avatar-large ${avatarClass(author.id)}`;
  $('#authorLargeAvatar').textContent = author.initials;
  $('#authorArticleCount').textContent = String(items.length);
  $('#authorReadCount').textContent = String(items.reduce((sum, item) => sum + item.hot, 0));
  $('#authorFollowers').textContent = `${author.baseFollowers + (followed ? 1 : 0)}`;
  $('#authorJoined').textContent = `${author.joined}加入`;
  $('#authorTopics').innerHTML = author.focus.map(label => `<a class="tag ${tagClass(label === '生活方式' ? label : '生活方式')}" href="#tag/${encodeURIComponent(label)}" data-tag="${label}">#${label}</a>`).join('');
  const followButton = $('#authorFollow');
  followButton.textContent = followed ? '已关注' : '关注作者';
  followButton.setAttribute('aria-pressed', String(followed));
  followButton.classList.toggle('button-primary', !followed);
  followButton.classList.toggle('button-secondary', followed);
  $('#authorHeading').textContent = `${author.name}的文章`;
  $$('[data-author-pick]').forEach(button => {
    const active = button.dataset.authorPick === author.id;
    button.classList.toggle('is-active', active);
    button.setAttribute('aria-pressed', String(active));
  });
  state.author.page = renderPagedArticles({
    items,
    list: $('#authorArticleList'),
    status: $('#authorStatus'),
    pagination: $('#authorPagination'),
    page: state.author.page,
    pageSize: state.author.pageSize,
    prefix: 'author',
    view: state.author.view,
    emptyTitle: '这位作者还没有发布文章',
    emptyText: '可以关注作者，或浏览其他作者的内容。'
  });
  $('#authorSort').value = state.author.sort;
  $('#authorPageSize').value = String(state.author.pageSize);
  $$('[data-author-view]').forEach(button => {
    const active = button.dataset.authorView === state.author.view;
    button.classList.toggle('is-active', active);
    button.setAttribute('aria-pressed', String(active));
  });
}

function setAccountTab(tab) {
  const valid = ['profile', 'favorites', 'history', 'preferences'];
  state.accountTab = valid.includes(tab) ? tab : 'profile';
  $$('[data-account-tab]').forEach(button => {
    const active = button.dataset.accountTab === state.accountTab;
    button.classList.toggle('is-active', active);
    button.setAttribute('aria-selected', String(active));
    button.tabIndex = active ? 0 : -1;
  });
  $$('[data-account-panel]').forEach(panel => { panel.hidden = panel.dataset.accountPanel !== state.accountTab; });
}

function renderAccount() {
  const account = state.account;
  $('#accountName').value = account.name;
  $('#accountEmail').value = account.email;
  $('#accountBio').value = account.bio;
  $('#accountDisplayName').textContent = account.name;
  $('#accountDisplayEmail').textContent = account.email;
  $('#accountAvatar').textContent = account.name.slice(0, 1);
  $('#favoriteCount').textContent = String(account.favorites.length);
  $('#historyCount').textContent = String(account.history.length);
  $('#followCount').textContent = String(account.followedAuthors.length);
  const favorites = account.favorites.map(findArticle).filter(Boolean);
  const history = account.history.map(findArticle).filter(Boolean);
  $('#favoritesList').innerHTML = favorites.length
    ? favorites.map(articleMarkup).join('')
    : '<div class="empty-state"><strong>还没有收藏文章</strong><span>在文章详情页点击“收藏”，内容会出现在这里。</span></div>';
  $('#historyList').innerHTML = history.length
    ? history.map(articleMarkup).join('')
    : '<div class="empty-state"><strong>还没有阅读记录</strong><span>打开任意文章后，这里会保留最近的阅读轨迹。</span></div>';
  $('#followedAuthors').innerHTML = account.followedAuthors.length
    ? account.followedAuthors.map(id => {
      const author = findAuthor(id);
      return `<a class="followed-author" href="#author/${author.id}" data-author-id="${author.id}"><span class="author-avatar ${avatarClass(author.id)}">${author.initials}</span><span><strong>${author.name}</strong><small>${author.role}</small></span></a>`;
    }).join('')
    : '<p class="account-hint">还没有关注作者。打开作者主页即可关注。</p>';
  const themeLabels = { system: '跟随系统', light: '浅色模式', dark: '深色模式' };
  $('#prefThemeNote').textContent = `当前显示偏好：${themeLabels[state.themePref] || '跟随系统'}`;
  setAccountTab(state.accountTab);
}

function archiveYears() {
  return [...new Set(allArticles.map(item => item.year))].sort((a, b) => b - a);
}

function monthLabel(key) {
  const [year, month] = key.split('-');
  return `${year} 年 ${Number(month)} 月`;
}

function sortArchiveItems(items, order) {
  return [...items].sort((a, b) => order === 'hot'
    ? b.hot - a.hot
    : b.publishedAt.localeCompare(a.publishedAt));
}

function renderArchiveGroups(pageItems) {
  const groups = new Map();
  pageItems.forEach(item => {
    if (!groups.has(item.monthKey)) groups.set(item.monthKey, []);
    groups.get(item.monthKey).push(item);
  });
  return [...groups.entries()]
    .sort((a, b) => b[0].localeCompare(a[0]))
    .map(([key, items]) => `<details class="archive-group" open>
      <summary class="archive-group-head"><span class="archive-dot" aria-hidden="true"></span><strong>${monthLabel(key)}</strong><span class="count-pill">${items.length} 篇</span></summary>
      <div class="article-list archive-list${state.archive.view === 'text' ? ' is-text' : ''}">${items.map(articleMarkup).join('')}</div>
    </details>`).join('');
}

function setArchiveYear(year) {
  const years = archiveYears();
  const normalized = year === 'all' || year === '' ? 'all' : years.includes(Number(year)) ? Number(year) : 'all';
  state.archive.year = normalized;
  state.archive.page = 1;
  renderArchivePage();
}

function renderArchivePage() {
  const years = archiveYears();
  const scoped = state.archive.year === 'all' ? allArticles : allArticles.filter(item => item.year === Number(state.archive.year));
  const items = sortArchiveItems(scoped, state.archive.sort);
  const monthCount = new Set(scoped.map(item => item.monthKey)).size;
  $('#archiveCount').textContent = `${items.length} 篇文章 · ${monthCount} 个月份`;
  $('#archiveYearChips').innerHTML = [`<button class="filter-chip${state.archive.year === 'all' ? ' is-active' : ''}" type="button" data-archive-year="all" aria-pressed="${state.archive.year === 'all'}">全部年份</button>`]
    .concat(years.map(year => `<button class="filter-chip${state.archive.year === Number(year) ? ' is-active' : ''}" type="button" data-archive-year="${year}" aria-pressed="${state.archive.year === Number(year)}">${year} 年</button>`)).join('');
  $$('[data-archive-view]').forEach(button => {
    const active = button.dataset.archiveView === state.archive.view;
    button.classList.toggle('is-active', active);
    button.setAttribute('aria-pressed', String(active));
  });
  state.archive.page = renderPagedArticles({
    items,
    list: $('#archiveList'),
    status: $('#archiveStatus'),
    pagination: $('#archivePagination'),
    page: state.archive.page,
    pageSize: state.archive.pageSize,
    prefix: 'archive',
    view: 'grid',
    emptyTitle: '这个年份暂时没有文章',
    emptyText: '换一个年份，或从最新内容继续浏览。',
    renderItems: renderArchiveGroups
  });
  $('#archiveSort').value = state.archive.sort;
  $('#archivePageSize').value = String(state.archive.pageSize);
}

const subscribeFrequencyLabels = { daily: '每日摘要', weekly: '每周精选', monthly: '每月合集' };

function renderSubscribePage() {
  const sub = state.subscribe;
  $('#subscribeEmail').value = sub.email;
  $$('[data-frequency]').forEach(input => { input.checked = input.value === sub.frequency; });
  $$('[data-subscribe-topic]').forEach(input => { input.checked = sub.topics.includes(input.value); });
  const statusCard = $('#subscribeStatusCard');
  statusCard.hidden = !sub.active;
  $('#subscribeUnsub').hidden = !sub.active;
  $('#subscribeSubmit').textContent = sub.active ? '更新订阅偏好' : '确认订阅';
  if (sub.active) {
    const date = new Date(sub.confirmedAt);
    const formatted = Number.isNaN(date.getTime()) ? '' : date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' });
    $('#subscribeStatusEmail').textContent = sub.email;
    $('#subscribeStatusMeta').textContent = `${subscribeFrequencyLabels[sub.frequency] || sub.frequency} · ${sub.topics.length ? sub.topics.join('、') : '全站内容'}${formatted ? ` · ${formatted} 订阅` : ''}`;
  }
}

function renderSitemapPage() {
  const tags = allTags();
  $('#sitemapCount').textContent = `${allArticles.length} 篇文章 · ${tags.length} 个标签 · ${authors.length} 位作者`;
  $('#sitemapTags').innerHTML = tags.map(label => `<a class="sitemap-link" href="#tag/${encodeURIComponent(label)}" data-tag="${label}">#${label}</a>`).join('');
  $('#sitemapAuthors').innerHTML = authors.map(author => `<a class="sitemap-link" href="#author/${author.id}" data-author-id="${author.id}"><span class="author-avatar avatar-${author.tone}">${author.initials}</span>${author.name}</a>`).join('');
  $('#sitemapArticles').innerHTML = sortArchiveItems(allArticles, 'new').map(item => `<a class="sitemap-article" href="#article/${encodeURIComponent(item.id)}" data-article-id="${item.id}"><span class="tag ${tagClass(item.category)}">${item.category}</span><span>${item.title}</span><time>${item.publishedAt}</time></a>`).join('');
}

function setLegalDoc(doc) {
  state.legalDoc = doc === 'privacy' ? 'privacy' : 'terms';
  $$('[data-legal-panel]').forEach(panel => { panel.hidden = panel.dataset.legalPanel !== state.legalDoc; });
  $$('[data-legal-tab]').forEach(button => {
    const active = button.dataset.legalTab === state.legalDoc;
    button.classList.toggle('is-active', active);
    button.setAttribute('aria-pressed', String(active));
  });
}

function setFieldError(input, error, message) {
  input.setAttribute('aria-invalid', String(Boolean(message)));
  error.hidden = !message;
  error.textContent = message || '';
}

function isEmail(value) { return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value); }
function isPhone(value) { return /^1[3-9]\d{9}$/.test(value); }

function initForms() {
  $$('.password-toggle').forEach(button => {
    button.addEventListener('click', () => {
      const input = button.previousElementSibling;
      const show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      button.textContent = show ? '隐藏' : '显示';
      button.setAttribute('aria-label', show ? '隐藏密码' : '显示密码');
    });
  });

  $('#loginForm').addEventListener('submit', event => {
    event.preventDefault();
    const account = $('#loginAccount');
    const password = $('#loginPassword');
    let valid = true;
    if (!isPhone(account.value.trim()) && !isEmail(account.value.trim())) {
      setFieldError(account, $('#loginAccountError'), '请输入有效的手机号或邮箱');
      valid = false;
    } else setFieldError(account, $('#loginAccountError'), '');
    if (password.value.length < 6) {
      setFieldError(password, $('#loginPasswordError'), '密码至少 6 位');
      valid = false;
    } else setFieldError(password, $('#loginPasswordError'), '');
    if (valid) showNotice('登录验证通过 · 这是界面原型，未连接账号服务');
  });

  $$('[data-oauth]').forEach(button => button.addEventListener('click', () => showNotice('第三方登录需在接入真实账号服务后开放')));

  let countdown = null;
  $('#codeButton').addEventListener('click', event => {
    if (countdown !== null) return;
    const account = $('#registerAccount');
    if (!isPhone(account.value.trim()) && !isEmail(account.value.trim())) {
      setFieldError(account, $('#registerAccountError'), '请先填写有效的手机号或邮箱');
      account.focus();
      return;
    }
    countdown = 60;
    const button = event.currentTarget;
    const hint = $('#codeHint');
    button.disabled = true;
    button.textContent = `${countdown}s 后重发`;
    hint.textContent = '验证码已发送（演示环境不会真正发送短信）';
    const timer = setInterval(() => {
      countdown -= 1;
      if (countdown <= 0) {
        clearInterval(timer);
        countdown = null;
        button.disabled = false;
        button.textContent = '重新获取';
      } else button.textContent = `${countdown}s 后重发`;
    }, 1000);
  });

  $('#registerForm').addEventListener('submit', event => {
    event.preventDefault();
    const account = $('#registerAccount');
    const code = $('#verifyCode');
    const password = $('#registerPassword');
    const confirm = $('#confirmPassword');
    const agree = $('#agreeTerms');
    let valid = true;
    if (!isPhone(account.value.trim()) && !isEmail(account.value.trim())) {
      setFieldError(account, $('#registerAccountError'), '请输入有效的手机号或邮箱'); valid = false;
    } else setFieldError(account, $('#registerAccountError'), '');
    if (!/^\d{4}$/.test(code.value.trim())) {
      setFieldError(code, $('#registerCodeError'), '请输入 4 位数字验证码'); valid = false;
    } else setFieldError(code, $('#registerCodeError'), '');
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,}$/.test(password.value)) {
      setFieldError(password, $('#registerPasswordError'), '密码需至少 8 位，并包含字母和数字'); valid = false;
    } else setFieldError(password, $('#registerPasswordError'), '');
    if (confirm.value !== password.value || !confirm.value) {
      setFieldError(confirm, $('#confirmError'), '两次输入的密码不一致'); valid = false;
    } else setFieldError(confirm, $('#confirmError'), '');
    if (!agree.checked) {
      showNotice('请先阅读并同意用户协议与隐私政策');
      valid = false;
    }
    if (valid) showNotice('注册信息验证通过 · 这是界面原型，未连接账号服务');
  });

  let forgotCountdown = null;
  $('#forgotCodeButton').addEventListener('click', event => {
    if (forgotCountdown !== null) return;
    const account = $('#forgotAccount');
    if (!isPhone(account.value.trim()) && !isEmail(account.value.trim())) {
      setFieldError(account, $('#forgotAccountError'), '请先填写有效的手机号或邮箱');
      account.focus();
      return;
    }
    setFieldError(account, $('#forgotAccountError'), '');
    forgotCountdown = 60;
    const button = event.currentTarget;
    const hint = $('#forgotCodeHint');
    button.disabled = true;
    button.textContent = `${forgotCountdown}s 后重发`;
    hint.textContent = '验证码已发送（演示环境不会真正发送）';
    const timer = setInterval(() => {
      forgotCountdown -= 1;
      if (forgotCountdown <= 0) {
        clearInterval(timer);
        forgotCountdown = null;
        button.disabled = false;
        button.textContent = '重新获取';
      } else button.textContent = `${forgotCountdown}s 后重发`;
    }, 1000);
  });

  $('#forgotForm').addEventListener('submit', event => {
    event.preventDefault();
    const account = $('#forgotAccount');
    const code = $('#forgotCode');
    const password = $('#forgotPassword');
    const confirm = $('#forgotConfirm');
    let valid = true;
    if (!isPhone(account.value.trim()) && !isEmail(account.value.trim())) {
      setFieldError(account, $('#forgotAccountError'), '请输入有效的手机号或邮箱'); valid = false;
    } else setFieldError(account, $('#forgotAccountError'), '');
    if (!/^\d{4}$/.test(code.value.trim())) {
      setFieldError(code, $('#forgotCodeError'), '请输入 4 位数字验证码'); valid = false;
    } else setFieldError(code, $('#forgotCodeError'), '');
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,}$/.test(password.value)) {
      setFieldError(password, $('#forgotPasswordError'), '密码需至少 8 位，并包含字母和数字'); valid = false;
    } else setFieldError(password, $('#forgotPasswordError'), '');
    if (!confirm.value || confirm.value !== password.value) {
      setFieldError(confirm, $('#forgotConfirmError'), '两次输入的密码不一致'); valid = false;
    } else setFieldError(confirm, $('#forgotConfirmError'), '');
    if (valid) showNotice('重置信息验证通过 · 这是界面原型，未连接账号服务');
  });

  $('#contactForm').addEventListener('submit', event => {
    event.preventDefault();
    const name = $('#contactName');
    const email = $('#contactEmail');
    const topic = $('#contactTopic');
    const message = $('#contactMessage');
    let valid = true;
    if (!name.value.trim() || name.value.trim().length < 2) {
      setFieldError(name, $('#contactNameError'), '请填写至少 2 个字的称呼'); valid = false;
    } else setFieldError(name, $('#contactNameError'), '');
    if (!isEmail(email.value.trim())) {
      setFieldError(email, $('#contactEmailError'), '请输入有效的邮箱地址'); valid = false;
    } else setFieldError(email, $('#contactEmailError'), '');
    if (!topic.value) {
      setFieldError(topic, $('#contactTopicError'), '请选择咨询类型'); valid = false;
    } else setFieldError(topic, $('#contactTopicError'), '');
    if (message.value.trim().length < 10) {
      setFieldError(message, $('#contactMessageError'), '请至少写 10 个字，方便我们理解你的问题'); valid = false;
    } else setFieldError(message, $('#contactMessageError'), '');
    if (valid) {
      showNotice('反馈已记录 · 这是界面原型，不会真正发送消息');
      $('#contactForm').reset();
    }
  });

  $('#accountProfileForm').addEventListener('submit', event => {
    event.preventDefault();
    const name = $('#accountName');
    const email = $('#accountEmail');
    const bio = $('#accountBio');
    let valid = true;
    if (name.value.trim().length < 2 || name.value.trim().length > 20) {
      setFieldError(name, $('#accountNameError'), '昵称需为 2–20 个字符'); valid = false;
    } else setFieldError(name, $('#accountNameError'), '');
    if (!isEmail(email.value.trim())) {
      setFieldError(email, $('#accountEmailError'), '请输入有效的邮箱地址'); valid = false;
    } else setFieldError(email, $('#accountEmailError'), '');
    if (bio.value.trim().length > 160) {
      setFieldError(bio, $('#accountBioError'), '个人简介请控制在 160 字以内'); valid = false;
    } else setFieldError(bio, $('#accountBioError'), '');
    if (!valid) return;
    state.account.name = name.value.trim();
    state.account.email = email.value.trim();
    state.account.bio = bio.value.trim();
    saveAccount();
    $('#accountDisplayName').textContent = state.account.name;
    $('#accountDisplayEmail').textContent = state.account.email;
    showNotice('个人资料已保存');
  });
}

function init() {
  initTheme();
  renderAll();
  initForms();
  initCarousel();

  $$('[data-route]').forEach(link => link.addEventListener('click', event => {
    event.preventDefault();
    if (link.dataset.legalDoc) state.legalDoc = link.dataset.legalDoc;
    setRoute(link.dataset.route, true);
  }));

  $('#menuToggle').addEventListener('click', () => {
    const menu = $('#mobileNav');
    menu.hidden = !menu.hidden;
    $('#menuToggle').setAttribute('aria-expanded', String(!menu.hidden));
    if (!menu.hidden) {
      $('#searchPanel').hidden = true;
      $('#searchToggle').setAttribute('aria-expanded', 'false');
    }
  });

  $('#searchToggle').addEventListener('click', () => {
    const panel = $('#searchPanel');
    panel.hidden = !panel.hidden;
    $('#searchToggle').setAttribute('aria-expanded', String(!panel.hidden));
    if (!panel.hidden) {
      $('#mobileNav').hidden = true;
      $('#menuToggle').setAttribute('aria-expanded', 'false');
      $('#searchInput').focus();
    }
  });

  $('#searchForm').addEventListener('submit', event => {
    event.preventDefault();
    submitSearch($('#searchInput').value);
  });

  $('#searchInlineForm').addEventListener('submit', event => {
    event.preventDefault();
    submitSearch($('#searchInlineInput').value);
  });

  $('#errorSearchForm').addEventListener('submit', event => {
    event.preventDefault();
    submitSearch($('#errorSearchInput').value);
  });

  $('#searchSort').addEventListener('change', event => {
    state.search.sort = event.target.value;
    state.search.page = 1;
    renderSearchResults();
  });
  $('#searchPageSize').addEventListener('change', event => {
    state.search.pageSize = Number(event.target.value);
    state.search.page = 1;
    renderSearchResults();
  });
  $$('[data-search-filter]').forEach(button => button.addEventListener('click', () => {
    state.search.filter = button.dataset.searchFilter;
    state.search.page = 1;
    renderSearchResults();
  }));
  $('#searchPagination').addEventListener('click', event => {
    const pageButton = event.target.closest('[data-search-page]');
    const directionButton = event.target.closest('[data-search-dir]');
    if (pageButton) state.search.page = Number(pageButton.dataset.searchPage);
    else if (directionButton) state.search.page += Number(directionButton.dataset.searchDir);
    else return;
    renderSearchResults();
  });

  $$('[data-legal-tab]').forEach(button => button.addEventListener('click', () => setLegalDoc(button.dataset.legalTab)));

  $('#tagCloud').addEventListener('click', event => {
    const button = event.target.closest('[data-tag-select]');
    if (button) setRoute('tag', true, button.dataset.tagSelect);
  });
  $$('[data-tag-view]').forEach(button => button.addEventListener('click', () => {
    state.tag.view = button.dataset.tagView;
    state.tag.page = 1;
    renderTagPage();
  }));
  $('#tagSort').addEventListener('change', event => {
    state.tag.sort = event.target.value;
    state.tag.page = 1;
    renderTagPage();
  });
  $('#tagPageSize').addEventListener('change', event => {
    state.tag.pageSize = Number(event.target.value);
    state.tag.page = 1;
    renderTagPage();
  });
  $('#tagPagination').addEventListener('click', event => {
    const pageButton = event.target.closest('[data-tag-page]');
    const directionButton = event.target.closest('[data-tag-dir]');
    if (pageButton) state.tag.page = Number(pageButton.dataset.tagPage);
    else if (directionButton) state.tag.page += Number(directionButton.dataset.tagDir);
    else return;
    renderTagPage();
  });

  $('#archiveYearChips').addEventListener('click', event => {
    const button = event.target.closest('[data-archive-year]');
    if (!button) return;
    const value = button.dataset.archiveYear === 'all' ? 'all' : Number(button.dataset.archiveYear);
    setArchiveYear(value);
    history.replaceState(null, '', value === 'all' ? '#archive' : `#archive/${value}`);
  });
  $$('[data-archive-view]').forEach(button => button.addEventListener('click', () => {
    state.archive.view = button.dataset.archiveView;
    renderArchivePage();
  }));
  $('#archiveSort').addEventListener('change', event => {
    state.archive.sort = event.target.value;
    state.archive.page = 1;
    renderArchivePage();
  });
  $('#archivePageSize').addEventListener('change', event => {
    state.archive.pageSize = Number(event.target.value);
    state.archive.page = 1;
    renderArchivePage();
  });
  $('#archivePagination').addEventListener('click', event => {
    const pageButton = event.target.closest('[data-archive-page]');
    const directionButton = event.target.closest('[data-archive-dir]');
    if (pageButton) state.archive.page = Number(pageButton.dataset.archivePage);
    else if (directionButton) state.archive.page += Number(directionButton.dataset.archiveDir);
    else return;
    renderArchivePage();
  });

  $('#subscribeForm').addEventListener('submit', event => {
    event.preventDefault();
    const email = $('#subscribeEmail');
    if (!isEmail(email.value.trim())) {
      setFieldError(email, $('#subscribeEmailError'), '请输入有效的邮箱地址');
      return;
    }
    setFieldError(email, $('#subscribeEmailError'), '');
    const topics = $$('[data-subscribe-topic]:checked').map(input => input.value);
    if (!topics.length) { showNotice('请至少选择一个感兴趣的内容分类'); return; }
    const frequency = $('[data-frequency]:checked');
    state.subscribe.email = email.value.trim();
    state.subscribe.frequency = frequency ? frequency.value : 'weekly';
    state.subscribe.topics = topics;
    state.subscribe.active = true;
    state.subscribe.confirmedAt = new Date().toISOString();
    saveSubscribe();
    renderSubscribePage();
    showNotice('订阅偏好已保存 · 演示原型未发送确认邮件');
  });
  $('#subscribeUnsub').addEventListener('click', () => {
    state.subscribe.active = false;
    state.subscribe.confirmedAt = '';
    saveSubscribe();
    renderSubscribePage();
    showNotice('已取消订阅，可随时重新订阅');
  });

  $$('[data-author-pick]').forEach(button => button.addEventListener('click', () => setRoute('author', true, button.dataset.authorPick)));
  $('#authorFollow').addEventListener('click', () => {
    const added = toggleListItem('followedAuthors', state.author.id);
    renderAuthorPage();
    showNotice(added ? `已关注${findAuthor(state.author.id).name}` : `已取消关注${findAuthor(state.author.id).name}`);
  });
  $$('[data-author-view]').forEach(button => button.addEventListener('click', () => {
    state.author.view = button.dataset.authorView;
    state.author.page = 1;
    renderAuthorPage();
  }));
  $('#authorSort').addEventListener('change', event => {
    state.author.sort = event.target.value;
    state.author.page = 1;
    renderAuthorPage();
  });
  $('#authorPageSize').addEventListener('change', event => {
    state.author.pageSize = Number(event.target.value);
    state.author.page = 1;
    renderAuthorPage();
  });
  $('#authorPagination').addEventListener('click', event => {
    const pageButton = event.target.closest('[data-author-page]');
    const directionButton = event.target.closest('[data-author-dir]');
    if (pageButton) state.author.page = Number(pageButton.dataset.authorPage);
    else if (directionButton) state.author.page += Number(directionButton.dataset.authorDir);
    else return;
    renderAuthorPage();
  });

  $$('[data-account-tab]').forEach(button => button.addEventListener('click', () => setAccountTab(button.dataset.accountTab)));
  $('#accountTabs').addEventListener('keydown', event => {
    if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return;
    event.preventDefault();
    const tabs = $$('[data-account-tab]');
    const current = tabs.findIndex(tab => tab.dataset.accountTab === state.accountTab);
    const next = (current + (event.key === 'ArrowRight' ? 1 : -1) + tabs.length) % tabs.length;
    setAccountTab(tabs[next].dataset.accountTab);
    tabs[next].focus();
  });

  $$('[data-scroll]').forEach(button => button.addEventListener('click', () => {
    $(`#${button.dataset.scroll}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }));

  $('#articleToc').addEventListener('click', event => {
    const link = event.target.closest('a[href^="#section-"]');
    if (!link) return;
    event.preventDefault();
    $(link.getAttribute('href'))?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    // 小屏下选中章节后自动收起目录，避免 sticky 栏遮挡正文
    if (window.matchMedia('(max-width: 1020px)').matches) {
      const card = $('#articleTocCard');
      if (card) card.open = false;
    }
  });

  // 视口跨越断点时，同步目录默认展开状态（桌面展开 / 窄屏折叠）
  const tocMedia = window.matchMedia('(max-width: 1020px)');
  const syncTocOnResize = () => {
    const card = $('#articleTocCard');
    if (card && state.route === 'article') card.open = !tocMedia.matches;
  };
  if (tocMedia.addEventListener) tocMedia.addEventListener('change', syncTocOnResize);
  else if (tocMedia.addListener) tocMedia.addListener(syncTocOnResize);

  $$('[data-view]').forEach(button => button.addEventListener('click', () => {
    state.view = button.dataset.view;
    renderAll();
  }));

  $$('[data-filter]').forEach(button => button.addEventListener('click', () => {
    state.filter = button.dataset.filter;
    state.page = 1;
    renderAll();
  }));

  $$('[data-page-size]').forEach(select => select.addEventListener('change', event => {
    state.pageSize = Number(event.target.value);
    state.page = 1;
    renderAll();
  }));

  $$('#sortSelect, #categorySort').forEach(select => select.addEventListener('change', event => {
    state.sort = event.target.value;
    state.page = 1;
    renderAll();
  }));

  document.addEventListener('click', event => {
    const pageButton = event.target.closest('[data-go-page]');
    const directionButton = event.target.closest('[data-page-dir]');
    const totalPages = Math.max(1, Math.ceil(getFilteredArticles().length / state.pageSize));
    if (pageButton) {
      state.page = Number(pageButton.dataset.goPage);
      renderArticleLists();
    } else if (directionButton) {
      state.page = Math.min(totalPages, Math.max(1, state.page + Number(directionButton.dataset.pageDir)));
      renderArticleLists();
    }
  });

  document.addEventListener('click', event => {
    const tagLink = event.target.closest('[data-tag]');
    if (tagLink) {
      event.preventDefault();
      setRoute('tag', true, tagLink.dataset.tag);
      return;
    }
    const authorLink = event.target.closest('[data-author-id]');
    if (authorLink) {
      event.preventDefault();
      setRoute('author', true, authorLink.dataset.authorId);
      return;
    }
    const articleLink = event.target.closest('[data-article-id]');
    if (articleLink) {
      event.preventDefault();
      setRoute('article', true, articleLink.dataset.articleId);
      return;
    }
    const articleAction = event.target.closest('[data-article-action]');
    if (articleAction) {
      const action = articleAction.dataset.articleAction;
      if (action === 'like') {
        const count = $('#likeCount');
        count.textContent = String(Number(count.textContent || 0) + 1);
        showNotice('感谢反馈');
      } else if (action === 'save') {
        const added = toggleListItem('favorites', state.currentArticleId);
        articleAction.textContent = added ? '已收藏' : '收藏';
        showNotice(added ? '已加入我的收藏' : '已从我的收藏移除');
      } else if (action === 'share') {
        const url = location.href;
        if (navigator.clipboard?.writeText) navigator.clipboard.writeText(url).then(() => showNotice('文章链接已复制')).catch(() => showNotice('请手动复制当前页面地址'));
        else showNotice('请手动复制当前页面地址');
      }
    }
  });

  document.addEventListener('keydown', event => { if (event.key === 'Escape') closePanels(); });
  window.addEventListener('hashchange', () => {
    const next = routeFromHash();
    setRoute(next.route, false, next.detail, next.anchor);
  });

  const initial = routeFromHash();
  setRoute(initial.route, false, initial.detail, initial.anchor);
}

document.addEventListener('DOMContentLoaded', init);

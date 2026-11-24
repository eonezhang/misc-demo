/* 知间 CMS 后台交互 —— 复用前台设计令牌与 zhijian-theme 持久化键 */
(function () {
  'use strict';

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));
  const THEME_KEY = 'zhijian-theme';
  const NAV_EXPANDED_KEY = 'zhijian-nav-expanded'; // 树形菜单展开态（独立于主题 / 站点键）

  const IMG = {
    travel: './assets/images/thumb-travel-1794800697.svg',
    culture: './assets/images/thumb-culture-1794800697.svg',
    tech: './assets/images/thumb-tech-1794800697.svg',
    life: './assets/images/thumb-life-1794800697.svg',
    hero: './assets/images/hero-featured-1794800697.svg',
    focus: './assets/images/slide-focus-1794800750.svg',
    city: './assets/images/slide-city-1794800750.svg',
    weekend: './assets/images/slide-weekend-1794800750.svg',
    people: './assets/images/thumb-people-1794800750.svg',
    design: './assets/images/thumb-design-1794800750.svg',
    note: './assets/images/thumb-note-1794800750.svg',
    slidetech: './assets/images/slide-tech-1794800750.svg'
  };

  // 媒体库数据源：文件夹 → 素材，封面选择 / 正文插入 / 媒体库页面三处复用
  const mediaFolders = [
    { id: 'illustration', name: '插画', tone: 'coral', builtin: true },
    { id: 'thumbnail', name: '缩略图', tone: 'blue', builtin: true },
    { id: 'brand', name: '品牌视觉', tone: 'amber', builtin: false },
    { id: 'uncategorized', name: '未分类', tone: 'green', builtin: true }
  ];
  const MEDIA_TYPES = [
    { id: 'all', label: '全部' }, { id: 'image', label: '图片' }, { id: 'vector', label: '矢量' },
    { id: 'video', label: '视频' }, { id: 'document', label: '文档' }, { id: 'other', label: '其他' }
  ];
  const MEDIA_LIBRARY = [
    { src: IMG.hero, name: '首页主推插画', file: 'hero-featured.svg', folderId: 'illustration', type: 'vector', size: 86, uploaded: '2026-11-16' },
    { src: IMG.focus, name: '专注阅读主题', file: 'slide-focus.svg', folderId: 'illustration', type: 'vector', size: 74, uploaded: '2026-11-16' },
    { src: IMG.city, name: '城市漫游主题', file: 'slide-city.svg', folderId: 'illustration', type: 'vector', size: 92, uploaded: '2026-11-15' },
    { src: IMG.weekend, name: '周末留白主题', file: 'slide-weekend.svg', folderId: 'illustration', type: 'vector', size: 68, uploaded: '2026-11-15' },
    { src: IMG.slidetech, name: '数字生活主题', file: 'slide-tech.svg', folderId: 'illustration', type: 'vector', size: 81, uploaded: '2026-11-14' },
    { src: IMG.travel, name: '城市旅行缩略图', file: 'thumb-travel.svg', folderId: 'thumbnail', type: 'vector', size: 42, uploaded: '2026-11-16' },
    { src: IMG.culture, name: '文化现场缩略图', file: 'thumb-culture.svg', folderId: 'thumbnail', type: 'vector', size: 39, uploaded: '2026-11-15' },
    { src: IMG.tech, name: '科技观察缩略图', file: 'thumb-tech.svg', folderId: 'thumbnail', type: 'vector', size: 45, uploaded: '2026-11-15' },
    { src: IMG.life, name: '生活方式缩略图', file: 'thumb-life.svg', folderId: 'thumbnail', type: 'vector', size: 37, uploaded: '2026-11-14' },
    { src: IMG.people, name: '人物场景插画', file: 'thumb-people.svg', folderId: 'thumbnail', type: 'vector', size: 51, uploaded: '2026-11-13' },
    { src: IMG.design, name: '设计灵感插画', file: 'thumb-design.svg', folderId: 'thumbnail', type: 'vector', size: 48, uploaded: '2026-11-12' },
    { src: IMG.note, name: '笔记手账插画', file: 'thumb-note.svg', folderId: 'thumbnail', type: 'vector', size: 44, uploaded: '2026-11-11' }
  ];
  const mediaBySrc = src => MEDIA_LIBRARY.find(m => m.src === src);
  const folderById = id => mediaFolders.find(f => f.id === id);
  const folderName = id => (folderById(id) || {}).name || '未分类';
  const typeLabel = id => (MEDIA_TYPES.find(t => t.id === id) || {}).label || '其他';
  function formatSize(kb) { return kb >= 1024 ? (kb / 1024).toFixed(1) + ' MB' : Math.round(kb) + ' KB'; }
  function detectFileType(name) {
    const ext = (name.split('.').pop() || '').toLowerCase();
    if (ext === 'svg') return 'vector';
    if (['png', 'jpg', 'jpeg', 'gif', 'webp', 'avif', 'bmp'].includes(ext)) return 'image';
    if (['mp4', 'webm', 'mov', 'm4v', 'avi'].includes(ext)) return 'video';
    if (['pdf', 'doc', 'docx', 'txt', 'md', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) return 'document';
    return 'other';
  }

  const categoryMeta = {
    '城市漫游': { tag: 'tag-coral', swatch: 'var(--pink-ink)' },
    '文化现场': { tag: 'tag-amber', swatch: 'var(--apricot-ink)' },
    '科技观察': { tag: 'tag-blue', swatch: 'var(--blue-ink)' },
    '生活方式': { tag: 'tag-green', swatch: 'var(--mint-ink)' }
  };

  // ============ RBAC：权限点 / 角色 / 用户 ============
  // 权限按业务域分组，角色持有权限 id，用户持有角色 id，形成 用户 → 角色 → 权限 三层模型
  const PERMISSION_GROUPS = [
    { id: 'content', name: '内容管理', hint: '文章与投稿的完整生命周期', perms: [
      { id: 'article.view', name: '查看文章', desc: '浏览后台文章列表与详情' },
      { id: 'article.create', name: '创建文章', desc: '新建文章与保存草稿' },
      { id: 'article.edit', name: '编辑文章', desc: '修改已存在的内容' },
      { id: 'article.delete', name: '删除文章', desc: '删除文章与草稿' },
      { id: 'article.review', name: '审核文章', desc: '通过或驳回投稿' }
    ] },
    { id: 'operation', name: '互动运营', hint: '读者互动与订阅运营', perms: [
      { id: 'comment.manage', name: '评论管理', desc: '审核、标记与删除评论' },
      { id: 'subscriber.manage', name: '订阅者管理', desc: '查看与维护邮件订阅' }
    ] },
    { id: 'system', name: '系统与设置', hint: '站点资源、成员与配置', perms: [
      { id: 'media.manage', name: '媒体库管理', desc: '上传与整理媒体素材' },
      { id: 'taxonomy.manage', name: '分类与标签', desc: '维护栏目分类与标签' },
      { id: 'analytics.view', name: '数据分析', desc: '查看站点统计报表' },
      { id: 'user.manage', name: '用户管理', desc: '查看、编辑与删除用户' },
      { id: 'role.manage', name: '角色与权限', desc: '配置角色及其权限' },
      { id: 'settings.manage', name: '系统设置', desc: '修改站点全局设置' }
    ] }
  ];
  const ALL_PERMISSIONS = PERMISSION_GROUPS.reduce((acc, g) => acc.concat(g.perms.map(p => p.id)), []);
  const permissionName = id => {
    for (const g of PERMISSION_GROUPS) {
      const p = g.perms.find(x => x.id === id);
      if (p) return p.name;
    }
    return id;
  };

  // 内置角色：superadmin 始终拥有全部权限；custom 角色可由管理员增删
  let roles = [
    { id: 'superadmin', name: '超级管理员', code: 'superadmin', tone: 'coral', desc: '站点最高权限，内置角色不可删除', builtin: true, permissions: ALL_PERMISSIONS.slice() },
    { id: 'editor', name: '编辑', code: 'editor', tone: 'blue', desc: '负责内容审核与日常运营', builtin: true, permissions: ['article.view', 'article.create', 'article.edit', 'article.review', 'comment.manage', 'media.manage', 'taxonomy.manage', 'analytics.view'] },
    { id: 'author', name: '作者', code: 'author', tone: 'amber', desc: '创作与管理自己的内容', builtin: true, permissions: ['article.view', 'article.create', 'article.edit', 'media.manage'] },
    { id: 'reader', name: '读者', code: 'reader', tone: 'green', desc: '注册用户，仅可访问前台互动', builtin: true, permissions: [] }
  ];
  const roleById = id => roles.find(r => r.id === id) || null;

  // 后台文章数据（含状态与阅读量），与前台内容对应
  const articleSeed = [
    ['城市里正在发生的七个微小变化', '城市漫游', '林见', 'published', 4210, IMG.travel, '2026-11-16'],
    ['一份适合周末的慢读清单', '文化现场', '沈知', 'published', 3890, IMG.culture, '2026-11-16'],
    ['当工具越来越懂我们，如何保持自己的判断', '科技观察', '陈默', 'published', 3560, IMG.tech, '2026-11-15'],
    ['把周末还给生活：一次不安排行程的两天', '生活方式', '林见', 'published', 2980, IMG.life, '2026-11-15'],
    ['一间社区书店，如何成为街区的客厅', '文化现场', '周予', 'published', 2740, IMG.people, '2026-11-14'],
    ['重新认识「附近」：城市观察的五个入口', '城市漫游', '林见', 'published', 2480, IMG.city, '2026-11-14'],
    ['给注意力一个安静的位置：三分钟深度阅读', '生活方式', '沈知', 'published', 2210, IMG.focus, '2026-11-12'],
    ['在熟悉街道发现新细节：一次无目的散步', '城市漫游', '林见', 'draft', 0, IMG.weekend, '2026-11-11'],
    ['把留白写进日程：让周末真正休息的原则', '生活方式', '沈知', 'published', 1980, IMG.design, '2026-11-10'],
    ['让工具退回工具的位置：轻量数字生活清单', '科技观察', '陈默', 'published', 1760, IMG.slidetech, '2026-11-09'],
    ['慢下来，是一种被低估的能力', '生活方式', '沈知', 'draft', 0, IMG.note, '2026-11-08'],
    ['从读不完到读得深：我的笔记方法', '文化现场', '周予', 'published', 1540, IMG.hero, '2026-11-07'],
    ['咖啡馆里的城市观察笔记', '城市漫游', '林见', 'reviewing', 0, IMG.city, '2026-11-17'],
    ['为什么我们越来越难以专注读完一本书', '文化现场', '周予', 'reviewing', 0, IMG.culture, '2026-11-17'],
    ['数字极简：我的手机使用反思', '科技观察', '陈默', 'reviewing', 0, IMG.tech, '2026-11-16'],
    ['一周不买东西的生活实验', '生活方式', '沈知', 'rejected', 0, IMG.life, '2026-11-15'],
    ['老城改造中的记忆与新生', '城市漫游', '林见', 'rejected', 0, IMG.people, '2026-11-14']
  ];

  // 文章状态：draft 草稿 / reviewing 审核中 / rejected 驳回 / published 已发布
  const articleStatusMeta = {
    draft: ['status-draft', '草稿'],
    reviewing: ['status-reviewing', '审核中'],
    rejected: ['status-rejected', '已驳回'],
    published: ['status-published', '已发布']
  };

  let articles = articleSeed.map((row, i) => ({
    id: 'm' + (i + 1), title: row[0], category: row[1], author: row[2],
    status: row[3], views: row[4], image: row[5], updated: row[6],
    submittedAt: row[3] === 'reviewing' || row[3] === 'rejected' ? row[6] : '',
    rejectReason: ''
  }));

  // 站点数据可在切换时被整体替换，故用 let（articles 亦为 let）
  let comments = [
    { id: 1, name: '读者 · 小满', initials: '满', tone: 'coral', text: '这篇关于慢阅读的文章真的很及时，最近总是被消息打断，准备试试文中的方法。', on: '给注意力一个安静的位置', status: 'pending', time: '10 分钟前' },
    { id: 2, name: '读者 · 阿岚', initials: '岚', tone: 'blue', text: '社区书店那篇看得很温暖，希望这样的空间越来越多。', on: '一间社区书店，如何成为街区的客厅', status: 'approved', time: '2 小时前' },
    { id: 3, name: '读者 · 林 pathway', initials: 'P', tone: 'green', text: '点击领取免费会员，加微信 xxxxx 了解详情！', on: '把周末还给生活', status: 'spam', time: '5 小时前' },
    { id: 4, name: '读者 · 何夕', initials: '何', tone: 'amber', text: '「附近」这个角度很新颖，期待更多关于城市观察的内容。', on: '重新认识「附近」', status: 'pending', time: '昨天' },
    { id: 5, name: '读者 · 阿哲', initials: '哲', tone: 'coral', text: '已经按清单调整了通知设置，清爽很多，感谢分享。', on: '让工具退回工具的位置', status: 'approved', time: '昨天' }
  ];

  let subscribers = [
    { email: 'reader01@example.com', topic: '生活方式', freq: '每周', time: '2026-11-16', active: true },
    { email: 'city_walker@example.com', topic: '城市漫游', freq: '每日', time: '2026-11-15', active: true },
    { email: 'booklover@example.com', topic: '文化现场', freq: '每周', time: '2026-11-14', active: true },
    { email: 'tech_min@example.com', topic: '科技观察', freq: '每月', time: '2026-11-12', active: true },
    { email: 'slowlife@example.com', topic: '生活方式', freq: '每周', time: '2026-11-10', active: false }
  ];

  // ============ 多站点：每站自带一套内容数据，后台同一时刻只操作一个站点 ============
  // 文章行格式：[标题, 分类, 作者, 状态, 阅读, 封面, 更新日期]
  function makeSiteArticles(prefix, rows) {
    return rows.map((row, i) => ({
      id: prefix + (i + 1), title: row[0], category: row[1], author: row[2],
      status: row[3], views: row[4], image: row[5], updated: row[6],
      submittedAt: row[3] === 'reviewing' || row[3] === 'rejected' ? row[6] : '',
      rejectReason: ''
    }));
  }

  const SITES = [
    {
      id: 'zhijian', name: '知间官方博客', domain: 'zhijian.blog', initial: '知', tone: 'pink',
      role: '超级管理员', roleCls: 'role-coral',
      articles: articles, comments: comments, subscribers: subscribers,
      chart: { data: [1820, 2340, 1980, 3120, 2760, 3480, 3910], max: 4200 }
    },
    {
      id: 'design-weekly', name: '设计周报', domain: 'design-weekly.zhijian.com', initial: '设', tone: 'blue',
      role: '编辑', roleCls: 'role-green',
      articles: makeSiteArticles('d', [
        ['第 24 期：留给空白的版面', '文化现场', '周予', 'published', 1480, IMG.design, '2026-11-16'],
        ['城市导视系统里的字体温度', '城市漫游', '林见', 'published', 1260, IMG.city, '2026-11-15'],
        ['一份关于配色克制的编辑手记', '文化现场', '周予', 'published', 1120, IMG.note, '2026-11-15'],
        ['当工具开始替我们做设计决定', '科技观察', '陈默', 'published', 980, IMG.slidetech, '2026-11-14'],
        ['把周报做成一份可收藏的读物', '生活方式', '沈知', 'published', 860, IMG.focus, '2026-11-13'],
        ['街区小店招牌的视觉考古', '城市漫游', '林见', 'published', 740, IMG.people, '2026-11-12'],
        ['慢阅读栏目改版说明', '文化现场', '周予', 'reviewing', 0, IMG.culture, '2026-11-17'],
        ['桌面上的一米阳光：工位观察', '生活方式', '沈知', 'draft', 0, IMG.life, '2026-11-11']
      ]),
      comments: [
        { id: 101, name: '读者 · 江禾', initials: '江', tone: 'blue', text: '导视字体那篇收藏了，街头观察的角度很受用。', on: '城市导视系统里的字体温度', status: 'pending', time: '18 分钟前' },
        { id: 102, name: '读者 · 小孟', initials: '孟', tone: 'green', text: '周报改版后的留白很舒服，期待纸质版。', on: '第 24 期：留给空白的版面', status: 'approved', time: '3 小时前' },
        { id: 103, name: '读者 · 阿园', initials: '园', tone: 'amber', text: '配色那篇希望能出续集，讲讲深色场景。', on: '一份关于配色克制的编辑手记', status: 'pending', time: '昨天' }
      ],
      subscribers: [
        { email: 'design_reader@example.com', topic: '文化现场', freq: '每周', time: '2026-11-16', active: true },
        { email: 'typefan@example.com', topic: '城市漫游', freq: '每周', time: '2026-11-14', active: true },
        { email: 'old_subscriber@example.com', topic: '科技观察', freq: '每月', time: '2026-11-08', active: false }
      ],
      chart: { data: [420, 610, 480, 720, 690, 880, 1040], max: 1200 }
    },
    {
      id: 'docs', name: '产品文档站', domain: 'docs.zhijian.com', initial: '产', tone: 'mint',
      role: '管理员', roleCls: 'role-blue',
      articles: makeSiteArticles('p', [
        ['快速开始：五分钟接入指南', '科技观察', '陈默', 'published', 460, IMG.slidetech, '2026-11-16'],
        ['内容模型与字段说明', '科技观察', '陈默', 'published', 380, IMG.tech, '2026-11-14'],
        ['常见问题与排障清单', '科技观察', '周予', 'published', 290, IMG.note, '2026-11-12'],
        ['多站点权限配置（草稿）', '科技观察', '陈默', 'draft', 0, IMG.focus, '2026-11-11'],
        ['API 更新日志待审核稿', '科技观察', '陈默', 'reviewing', 0, IMG.design, '2026-11-17']
      ]),
      comments: [
        { id: 201, name: '开发者 · 阿凯', initials: '凯', tone: 'green', text: '接入指南里的示例很清晰，照着走通了。', on: '快速开始：五分钟接入指南', status: 'pending', time: '40 分钟前' },
        { id: 202, name: '开发者 · 木子', initials: '木', tone: 'coral', text: '字段说明那页能不能补充多选字段的例子？', on: '内容模型与字段说明', status: 'approved', time: '昨天' }
      ],
      subscribers: [
        { email: 'dev_team@example.com', topic: '科技观察', freq: '每周', time: '2026-11-15', active: true },
        { email: 'qa_group@example.com', topic: '科技观察', freq: '每月', time: '2026-11-09', active: false }
      ],
      chart: { data: [120, 180, 150, 240, 210, 280, 330], max: 400 }
    }
  ];

  const SITE_KEY = 'zhijian-current-site';
  let currentSiteId = SITES[0].id;
  try {
    const storedSiteId = localStorage.getItem(SITE_KEY);
    if (storedSiteId && SITES.some(s => s.id === storedSiteId)) currentSiteId = storedSiteId;
  } catch (e) { /* 隐私模式下使用默认站点 */ }

  function activeSite() { return SITES.find(s => s.id === currentSiteId) || SITES[0]; }

  // 切换时把工作数组整体指向目标站点；旧站点此前的增删改已在其数组上，无需额外序列化
  function applySiteData(site) {
    articles = site.articles;
    comments = site.comments;
    subscribers = site.subscribers;
    recomputeTagCounts();
  }

  // 统一用户表：团队成员(staff)与注册用户(member)共用，通过 roleIds 关联 RBAC 角色
  let users = [
    { id: 'u-admin', name: '管理员', email: 'admin@zhijian', initials: '管', tone: 'coral', type: 'staff', roleIds: ['superadmin'], focus: '站点运营', followers: 0, favorites: 0, history: 0, joined: '2022-01-08', status: 'active', lastActive: '刚刚' },
    { id: 'u-lin', name: '林见', email: 'lin@zhijian', initials: '林', tone: 'coral', type: 'staff', roleIds: ['author'], focus: '城市漫游 · 生活方式', followers: 1280, favorites: 0, history: 0, joined: '2023-03-18', status: 'active', lastActive: '今天 09:41' },
    { id: 'u-zhou', name: '周予', email: 'zhou@zhijian', initials: '周', tone: 'amber', type: 'staff', roleIds: ['author', 'editor'], focus: '文化现场 · 阅读方法', followers: 964, favorites: 0, history: 0, joined: '2022-07-02', status: 'active', lastActive: '今天 08:15' },
    { id: 'u-chen', name: '陈默', email: 'chen@zhijian', initials: '陈', tone: 'blue', type: 'staff', roleIds: ['author'], focus: '科技观察 · 数字生活', followers: 842, favorites: 0, history: 0, joined: '2024-02-11', status: 'active', lastActive: '昨天 21:30' },
    { id: 'u-shen', name: '沈知', email: 'shen@zhijian', initials: '沈', tone: 'green', type: 'staff', roleIds: ['author'], focus: '阅读方法 · 慢生活', followers: 1106, favorites: 0, history: 0, joined: '2023-09-05', status: 'inactive', lastActive: '3 天前' },
    { id: 'u-xiaoman', name: '小满', email: 'xiaoman@example.com', initials: '满', tone: 'coral', type: 'member', roleIds: ['reader'], focus: '—', followers: 0, favorites: 8, history: 23, joined: '2026-11-16', status: 'active', lastActive: '2 小时前' },
    { id: 'u-alan', name: '阿岚', email: 'alan@example.com', initials: '岚', tone: 'blue', type: 'member', roleIds: ['reader'], focus: '—', followers: 0, favorites: 5, history: 17, joined: '2026-11-14', status: 'active', lastActive: '昨天' },
    { id: 'u-hexi', name: '何夕', email: 'hexi@example.com', initials: '何', tone: 'amber', type: 'member', roleIds: ['reader'], focus: '—', followers: 0, favorites: 12, history: 41, joined: '2026-11-11', status: 'active', lastActive: '3 天前' },
    { id: 'u-azhe', name: '阿哲', email: 'azhe@example.com', initials: '哲', tone: 'green', type: 'member', roleIds: ['reader'], focus: '—', followers: 0, favorites: 3, history: 9, joined: '2026-11-08', status: 'inactive', lastActive: '2 周前' }
  ];

  // 标签统计随当前站点文章变化，切换站点时重算（调用处保持 allTagCounts 引用不变）
  let allTagCounts = [];
  function recomputeTagCounts() {
    const map = {};
    articles.forEach(a => {
      const tags = {
        '城市漫游': ['城市观察', '散步', '附近', '城市漫游'],
        '文化现场': ['读者故事', '书店', '阅读现场', '文化现场'],
        '科技观察': ['数字生活', '工具', '注意力', '科技观察'],
        '生活方式': ['慢生活', '周末', '留白', '生活方式']
      }[a.category] || [];
      tags.forEach(t => { map[t] = (map[t] || 0) + 1; });
    });
    allTagCounts = Object.entries(map).sort((a, b) => b[1] - a[1]);
  }
  recomputeTagCounts();

  const state = {
    view: 'overview',
    articleFilter: 'all',
    articleQuery: '',
    articleSort: 'new',
    articlePage: 1,
    pageSize: 5,
    reviewFilter: 'reviewing',
    reviewQuery: '',
    reviewPage: 1,
    commentFilter: 'all',
    selectedArticles: new Set(),
    editorTags: [],
    selectedCover: IMG.travel,
    mediaView: 'gallery',
    mediaFolder: 'all',
    mediaType: 'all',
    mediaQuery: '',
    mediaSort: 'new',
    userTab: 'list',
    userQuery: '',
    userRoleFilter: 'all',
    userStatusFilter: 'all',
    userTypeFilter: 'all',
    selectedRoleId: 'superadmin'
  };

  const viewNames = {
    overview: '概览', analytics: '数据分析', articles: '文章管理', review: '文章审核', editor: '新建文章',
    media: '媒体库', comments: '评论管理', taxonomy: '分类与标签',
    users: '用户管理', subscribers: '订阅者', settings: '系统设置'
  };

  let noticeTimer = null;
  function showNotice(message) {
    const el = $('#adminNotice');
    el.textContent = message;
    el.hidden = false;
    clearTimeout(noticeTimer);
    noticeTimer = setTimeout(() => { el.hidden = true; }, 2600);
  }

  function escapeHtml(str) {
    return String(str).replace(/[&<>"']/g, ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[ch]));
  }

  // ============ Theme ============
  function initTheme() {
    const media = window.matchMedia('(prefers-color-scheme: dark)');
    let stored;
    try { stored = localStorage.getItem(THEME_KEY); } catch (e) { stored = null; }
    let pref = ['light', 'dark', 'system'].includes(stored) ? stored : 'system';

    function apply(next, persist) {
      pref = ['light', 'dark', 'system'].includes(next) ? next : 'system';
      if (persist) { try { localStorage.setItem(THEME_KEY, pref); } catch (e) {} }
      const resolved = pref === 'system' ? (media.matches ? 'dark' : 'light') : pref;
      document.documentElement.dataset.themePref = pref;
      document.documentElement.dataset.themeResolved = resolved;
      const meta = $('meta[name="theme-color"]');
      if (meta) meta.content = resolved === 'dark' ? '#151917' : '#fcfbf8';
      const toggle = $('#adminThemeToggle');
      const isDark = resolved === 'dark';
      toggle.setAttribute('aria-checked', String(isDark));
      toggle.setAttribute('aria-label', isDark ? '深色模式已开启，点击切换到浅色模式' : '浅色模式已开启，点击切换到深色模式');
      $$('[data-theme-choice]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.themeChoice === pref)));
    }

    apply(pref, false);
    const onSys = () => { if (pref === 'system') apply('system', false); };
    if (media.addEventListener) media.addEventListener('change', onSys);
    else if (media.addListener) media.addListener(onSys);

    $('#adminThemeToggle').addEventListener('click', () => {
      const resolved = document.documentElement.dataset.themeResolved;
      apply(resolved === 'dark' ? 'light' : 'dark', true);
      showNotice(resolved === 'dark' ? '已切换到浅色模式' : '已切换到深色模式');
    });
    $$('[data-theme-choice]').forEach(b => b.addEventListener('click', () => {
      apply(b.dataset.themeChoice, true);
      showNotice('显示偏好已保存');
    }));
  }

  // ============ Routing ============
  function setView(view, pushHash) {
    if (!viewNames[view]) view = 'overview';
    state.view = view;
    $$('.admin-view').forEach(section => { section.hidden = section.dataset.view !== view; });
    $$('.nav-item').forEach(a => {
      const active = a.dataset.view === view;
      a.classList.toggle('is-active', active);
      if (active) a.setAttribute('aria-current', 'page');
      else a.removeAttribute('aria-current');
    });
    $('#crumbCurrent').textContent = viewNames[view];
    if (pushHash && location.hash !== '#' + view) history.pushState(null, '', '#' + view);
    if (window.innerWidth <= 980) closeMobileNav();
    window.scrollTo({ top: 0, behavior: 'auto' });
    renderView(view);
    // 渲染后再同步：角标已更新，has-active / 强制展开 / 提醒点均读取最新 DOM
    syncNavTree(view);
  }

  function renderView(view) {
    const renderers = {
      overview: renderOverview, analytics: renderAnalytics, articles: renderArticles, review: renderReview,
      editor: renderEditor, media: renderMedia, comments: renderComments,
      taxonomy: renderTaxonomy, users: renderUsers, subscribers: renderSubscribers,
      settings: renderSettings
    };
    if (renderers[view]) renderers[view]();
  }

  // ============ Overview ============
  function renderOverview() {
    const published = articles.filter(a => a.status === 'published');
    const totalViews = articles.reduce((s, a) => s + a.views, 0);
    const pending = comments.filter(c => c.status === 'pending').length;
    $('#statArticles').textContent = articles.length;
    $('#statNewThisMonth').textContent = articles.filter(a => a.updated >= '2026-11-10').length;
    $('#statViews').textContent = totalViews >= 10000 ? (totalViews / 10000).toFixed(1) + '万' : totalViews.toLocaleString();
    $('#statComments').textContent = pending;
    $('#statCommentsNew').textContent = pending;
    $('#statSubscribers').textContent = subscribers.filter(s => s.active).length;
    $('#navArticleCount').textContent = articles.length;
    $('#navReviewCount').textContent = articles.filter(a => a.status === 'reviewing').length;
    $('#navCommentCount').textContent = pending;

    const now = new Date();
    const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][now.getDay()];
    $('#overviewDate').textContent = `今天是 ${now.getMonth() + 1} 月 ${now.getDate()} 日 ${week}，这里是你站点的最新动态。`;

    $('#recentArticlesBody').innerHTML = articles.slice().sort((a, b) => b.updated.localeCompare(a.updated)).slice(0, 5).map(a => `
      <tr><td class="title-cell"><a href="#articles" data-view="articles">${escapeHtml(a.title)}</a></td>
      <td><span class="tag ${categoryMeta[a.category].tag}">${a.category}</span></td>
      <td>${statusPill(a.status)}</td><td>${a.views.toLocaleString()}</td><td class="meta">${a.updated}</td></tr>`).join('');

    // 活动动态同样取自当前站点，避免切站后残留上一站的文章与数字
    const byUpdated = list => list.slice().sort((a, b) => b.updated.localeCompare(a.updated));
    const latestPublished = byUpdated(articles.filter(a => a.status === 'published'))[0];
    const latestDraft = byUpdated(articles.filter(a => a.status === 'draft'))[0];
    const activeSubs = subscribers.filter(s => s.active).length;
    const activities = [
      { icon: '📝', text: latestPublished ? `<strong>${escapeHtml(latestPublished.author)}</strong> 发布了《${escapeHtml(latestPublished.title)}》` : '暂无已发布的文章', time: latestPublished ? latestPublished.updated : '—' },
      { icon: '💬', text: `有 <strong>${pending} 条评论</strong>等待审核`, time: '今天 09:40' },
      { icon: '✉️', text: `<strong>${activeSubs} 位</strong>读者订阅了内容更新`, time: '昨天 20:15' },
      { icon: '✏️', text: latestDraft ? `<strong>${escapeHtml(latestDraft.author)}</strong> 更新了草稿《${escapeHtml(latestDraft.title)}》` : '暂无进行中的草稿', time: latestDraft ? latestDraft.updated : '—' }
    ];
    $('#activityList').innerHTML = activities.map(a => `<li class="activity-item"><span class="activity-icon">${a.icon}</span><div class="activity-text">${a.text}<span class="activity-time">${a.time}</span></div></li>`).join('');

    renderLineChart();
    renderDonut();
  }

  function statusPill(status) {
    const map = Object.assign({}, articleStatusMeta, {
      pending: ['status-pending', '待审核'], approved: ['status-approved', '已通过'],
      spam: ['status-spam', '垃圾'], active: ['status-active', '正常'], inactive: ['status-inactive', '停用']
    });
    const [cls, label] = map[status] || ['status-draft', status];
    return `<span class="status-pill ${cls}">${label}</span>`;
  }

  // ============ Charts ============
  function renderLineChart() {
    const siteChart = activeSite().chart;
    const data = siteChart.data;
    const labels = ['11/10', '11/11', '11/12', '11/13', '11/14', '11/15', '11/16'];
    const w = 640, h = 220, padL = 8, padR = 8, padT = 24, padB = 28;
    const max = siteChart.max;
    const innerW = w - padL - padR, innerH = h - padT - padB;
    const pts = data.map((v, i) => ({
      x: padL + (innerW * i) / (data.length - 1),
      y: padT + innerH - (v / max) * innerH
    }));
    const line = pts.map((p, i) => (i ? 'L' : 'M') + p.x.toFixed(1) + ' ' + p.y.toFixed(1)).join(' ');
    const area = line + ` L ${pts[pts.length - 1].x.toFixed(1)} ${padT + innerH} L ${pts[0].x.toFixed(1)} ${padT + innerH} Z`;
    const grid = [0, 0.5, 1].map(r => `<line class="chart-grid" x1="${padL}" x2="${w - padR}" y1="${padT + innerH * r}" y2="${padT + innerH * r}"/>`).join('');
    const xlabels = labels.map((l, i) => `<text class="chart-label" x="${pts[i].x}" y="${h - 6}" text-anchor="middle">${l}</text>`).join('');
    const dots = pts.map((p, i) => `<circle class="chart-point" cx="${p.x}" cy="${p.y}" r="4"/>` + (i === pts.length - 1 ? `<text class="chart-value-label" x="${p.x - 6}" y="${p.y - 12}" text-anchor="end">${data[i].toLocaleString()}</text>` : '')).join('');
    $('#lineChart').innerHTML = `<svg viewBox="0 0 ${w} ${h}" preserveAspectRatio="xMidYMid meet">${grid}<path class="chart-area" d="${area}"/><path class="chart-line" d="${line}"/>${dots}${xlabels}</svg>`;
  }

  function renderDonut() {
    const counts = { '城市漫游': 0, '文化现场': 0, '科技观察': 0, '生活方式': 0 };
    articles.forEach(a => { counts[a.category]++; });
    const total = articles.length || 1;
    const colors = ['var(--pink-ink)', 'var(--apricot-ink)', 'var(--blue-ink)', 'var(--mint-ink)'];
    let acc = 0;
    const segments = Object.entries(counts).map(([name, val], i) => {
      const start = (acc / total) * 360;
      const end = ((acc + val) / total) * 360;
      acc += val;
      return `${colors[i]} ${start}deg ${end}deg`;
    }).join(', ');
    const donut = $('#donutChart');
    donut.style.background = `conic-gradient(${segments})`;
    $('#donutTotal').textContent = articles.length;
    $('#donutLegend').innerHTML = Object.entries(counts).map(([name, val], i) => `
      <li><span class="swatch" style="background:${colors[i]}"></span><span class="legend-name">${name}</span><span class="legend-val">${val}</span></li>`).join('');
  }

  // ============ Articles ============
  function getFilteredArticles() {
    let list = articles.slice();
    if (state.articleFilter !== 'all') list = list.filter(a => a.status === state.articleFilter);
    if (state.articleQuery) {
      const q = state.articleQuery.toLowerCase();
      list = list.filter(a => a.title.toLowerCase().includes(q) || a.category.includes(q));
    }
    if (state.articleSort === 'hot') list.sort((a, b) => b.views - a.views);
    else if (state.articleSort === 'title') list.sort((a, b) => a.title.localeCompare(b.title, 'zh'));
    else list.sort((a, b) => b.updated.localeCompare(a.updated));
    return list;
  }

  function renderArticles() {
    $('#cntAll').textContent = articles.length;
    ['published', 'reviewing', 'draft', 'rejected'].forEach(s => {
      const el = $('#cntArticle-' + s);
      if (el) el.textContent = articles.filter(a => a.status === s).length;
    });
    $$('#articleStatusFilter .filter-chip').forEach(b => b.classList.toggle('is-active', b.dataset.status === state.articleFilter));

    const list = getFilteredArticles();
    const pages = Math.max(1, Math.ceil(list.length / state.pageSize));
    if (state.articlePage > pages) state.articlePage = pages;
    const start = (state.articlePage - 1) * state.pageSize;
    const pageItems = list.slice(start, start + state.pageSize);

    $('#articlesBody').innerHTML = pageItems.length ? pageItems.map(a => `
      <tr class="article-row">
        <td class="cell-check"><input type="checkbox" class="row-check" data-id="${a.id}" ${state.selectedArticles.has(a.id) ? 'checked' : ''} aria-label="选择 ${escapeHtml(a.title)}"></td>
        <td class="title-cell cell-title" data-label="标题"><a href="#editor" data-view="editor">${escapeHtml(a.title)}</a></td>
        <td class="cell-category" data-label="分类"><span class="tag ${categoryMeta[a.category].tag}">${a.category}</span></td>
        <td class="cell-author" data-label="作者">${escapeHtml(a.author)}</td>
        <td class="cell-status" data-label="状态">${statusPill(a.status)}</td>
        <td class="cell-views meta" data-label="阅读">${a.views.toLocaleString()}</td>
        <td class="cell-date meta" data-label="更新">${a.updated}</td>
        <td class="cell-actions"><div class="row-actions">
          <button class="icon-action" type="button" data-article-action="edit" data-id="${a.id}" aria-label="编辑" title="编辑"><svg viewBox="0 0 24 24"><path d="M12 20h9M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg></button>
          <button class="icon-action is-danger" type="button" data-article-action="delete" data-id="${a.id}" aria-label="删除" title="删除"><svg viewBox="0 0 24 24"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6"/></svg></button>
        </div></td>
      </tr>`).join('') : `<tr class="empty-row"><td colspan="8"><div class="empty-state"><strong>没有匹配的文章</strong>试试调整筛选条件或搜索关键词</div></td></tr>`;

    $('#articlesResultNote').textContent = `共 ${list.length} 篇文章 · 第 ${state.articlePage}/${pages} 页`;
    $('#articlesPagination').innerHTML = buildPagination(state.articlePage, pages);
    const allOnPageSelected = pageItems.length > 0 && pageItems.every(a => state.selectedArticles.has(a.id));
    ['#selectAllArticles', '#selectAllArticlesMobile'].forEach(sel => {
      const box = $(sel);
      if (box) box.checked = allOnPageSelected;
    });
    updateBulkBar();
  }

  function buildPagination(current, pages) {
    if (pages <= 1) return '';
    let html = `<button class="page-number" type="button" data-page-dir="-1" ${current === 1 ? 'disabled' : ''} aria-label="上一页">‹</button>`;
    for (let i = 1; i <= pages; i++) {
      html += `<button class="page-number ${i === current ? 'is-current' : ''}" type="button" data-go-page="${i}" ${i === current ? 'aria-current="page"' : ''}>${i}</button>`;
    }
    html += `<button class="page-number" type="button" data-page-dir="1" ${current === pages ? 'disabled' : ''} aria-label="下一页">›</button>`;
    return html;
  }

  function updateBulkBar() {
    let bar = $('#bulkBar');
    const count = state.selectedArticles.size;
    if (count) {
      if (!bar) {
        bar = document.createElement('div');
        bar.id = 'bulkBar';
        bar.className = 'bulk-bar';
        bar.innerHTML = `<span>已选择 <strong id="bulkCount">0</strong> 篇文章</span><button class="button button-secondary button-small" type="button" id="bulkDelete">批量删除</button><button class="button button-secondary button-small" type="button" id="bulkClear">取消</button>`;
        $('#view-articles .panel').insertBefore(bar, $('.table-scroll', $('#view-articles .panel')));
      }
      $('#bulkCount').textContent = count;
      bar.classList.add('is-visible');
    } else if (bar) bar.classList.remove('is-visible');
  }

  function deleteArticles(ids) {
    articles = articles.filter(a => !ids.includes(a.id));
    ids.forEach(id => state.selectedArticles.delete(id));
    showNotice(`已删除 ${ids.length} 篇文章`);
    renderArticles();
  }

  // ============ Review ============
  function getReviewItems() {
    // 进入审核队列的：审核中 / 已通过 / 已驳回，按提交时间倒序
    let list = articles.filter(a => ['reviewing', 'published', 'rejected'].includes(a.status));
    if (state.reviewFilter !== 'all') list = list.filter(a => a.status === state.reviewFilter);
    if (state.reviewQuery) {
      const q = state.reviewQuery.toLowerCase();
      list = list.filter(a => a.title.toLowerCase().includes(q) || a.author.toLowerCase().includes(q));
    }
    return list.sort((a, b) => (b.submittedAt || b.updated).localeCompare(a.submittedAt || a.updated));
  }

  function renderReview() {
    const pending = articles.filter(a => a.status === 'reviewing').length;
    const approved = articles.filter(a => a.status === 'published').length;
    const rejected = articles.filter(a => a.status === 'rejected').length;
    const handled = approved + rejected;
    $('#reviewStatPending').textContent = pending;
    $('#reviewStatApproved').textContent = approved;
    $('#reviewStatRejected').textContent = rejected;
    $('#reviewStatRate').textContent = handled ? Math.round((approved / handled) * 100) + '%' : '—';
    $('#navReviewCount').textContent = pending;

    $('#reviewCnt-reviewing').textContent = pending;
    $('#reviewCnt-published').textContent = approved;
    $('#reviewCnt-rejected').textContent = rejected;
    $('#reviewCnt-all').textContent = pending + approved + rejected;
    $$('#reviewFilter .filter-chip').forEach(b => b.classList.toggle('is-active', b.dataset.status === state.reviewFilter));

    const list = getReviewItems();
    const pageSize = 4;
    const pages = Math.max(1, Math.ceil(list.length / pageSize));
    if (state.reviewPage > pages) state.reviewPage = pages;
    const pageItems = list.slice((state.reviewPage - 1) * pageSize, state.reviewPage * pageSize);

    $('#reviewList').innerHTML = pageItems.length ? pageItems.map(a => reviewItemMarkup(a)).join('')
      : `<div class="empty-state"><strong>这里暂时没有文章</strong>调整筛选条件或搜索关键词试试</div>`;
    $('#reviewResultNote').textContent = `共 ${list.length} 篇 · 第 ${state.reviewPage}/${pages} 页`;
    $('#reviewPagination').innerHTML = buildPagination(state.reviewPage, pages);
  }

  function reviewItemMarkup(a) {
    const submitted = a.submittedAt || a.updated;
    const meta = `
      <div class="review-meta">
        <span class="tag ${categoryMeta[a.category].tag}">${a.category}</span>
        ${statusPill(a.status)}
        <span class="review-submitted">提交：<strong>${escapeHtml(a.author)}</strong> · ${submitted}</span>
      </div>`;
    let actions = '';
    if (a.status === 'reviewing') {
      actions = `<button class="review-btn btn-approve" type="button" data-review-action="approve" data-id="${a.id}">✓ 通过</button>
        <button class="review-btn btn-reject" type="button" data-review-action="reject-open" data-id="${a.id}">驳回</button>`;
    } else if (a.status === 'rejected') {
      actions = `<button class="review-btn btn-reopen" type="button" data-review-action="reopen" data-id="${a.id}">重新审核</button>`;
    } else {
      actions = `<span class="review-done">✓ 已通过并发布</span>`;
    }
    const reason = a.status === 'rejected' && a.rejectReason
      ? `<div class="review-reason"><strong>驳回原因：</strong>${escapeHtml(a.rejectReason)}</div>` : '';
    const rejectForm = a.status === 'reviewing'
      ? `<div class="review-reject-form" id="rejectForm-${a.id}" hidden>
          <label>驳回原因（可选）<textarea id="rejectReason-${a.id}" placeholder="简要说明需要修改的地方，便于作者调整…" maxlength="200"></textarea></label>
          <div class="review-form-btns">
            <button class="button button-primary button-small" type="button" data-review-action="reject-confirm" data-id="${a.id}">确认驳回</button>
            <button class="button button-secondary button-small" type="button" data-review-action="reject-cancel" data-id="${a.id}">取消</button>
          </div>
        </div>` : '';
    return `<article class="review-item" data-review-id="${a.id}">
      <img class="review-thumb" src="${a.image}" alt="" loading="lazy">
      <div class="review-body"><h3 class="review-title">${escapeHtml(a.title)}</h3>${meta}${reason}</div>
      <div class="review-actions">${actions}</div>
      ${rejectForm}
    </article>`;
  }

  function handleReviewAction(action, id) {
    const a = articles.find(x => x.id === id);
    if (!a) return;
    if (action === 'approve') {
      a.status = 'published';
      a.rejectReason = '';
      showNotice('已通过审核并发布到前台');
    } else if (action === 'reject-open') {
      const form = $('#rejectForm-' + id);
      if (form) form.hidden = false;
      return;
    } else if (action === 'reject-cancel') {
      const form = $('#rejectForm-' + id);
      if (form) form.hidden = true;
      return;
    } else if (action === 'reject-confirm') {
      const reason = ($('#rejectReason-' + id)?.value || '').trim();
      a.status = 'rejected';
      a.rejectReason = reason;
      showNotice('已驳回，作者将收到修改提示');
    } else if (action === 'reopen') {
      a.status = 'reviewing';
      a.rejectReason = '';
      a.submittedAt = new Date().toISOString().slice(0, 10);
      showNotice('已重新提交审核');
    } else return;
    a.updated = new Date().toISOString().slice(0, 10);
    renderReview();
    renderArticles();
  }

  // ============ Editor ============
  function renderEditor() {
    renderCoverPreview();
    renderEditorTags();
  }

  function renderCoverPreview() {
    const meta = mediaBySrc(state.selectedCover) || MEDIA_LIBRARY[0];
    $('#coverPreview').src = meta.src;
    $('#coverPreview').alt = meta.name;
    $('#coverName').textContent = meta.name;
    $('#coverFile').textContent = meta.file;
  }

  function renderEditorTags() {
    $('#editorTags').innerHTML = state.editorTags.map((t, i) => `<span class="tag-chip">#${escapeHtml(t)}<button type="button" data-remove-tag="${i}" aria-label="移除标签 ${escapeHtml(t)}">×</button></span>`).join('');
  }

  function addEditorTag() {
    const input = $('#editorTagInput');
    const val = input.value.trim().replace(/^#/, '');
    if (val && !state.editorTags.includes(val)) state.editorTags.push(val);
    input.value = '';
    renderEditorTags();
  }

  // ============ 顶栏：消息通知 & 账号菜单 ============
  let notifications = [];
  let openPopover = null; // 'notif' | 'user' | null

  function buildNotifications() {
    const items = [];
    comments.filter(c => c.status === 'pending').forEach(c => {
      items.push({ id: 'c-' + c.id, tone: 'coral', icon: 'comment', title: '新评论待审核',
        text: `${c.name} 评论了《${c.on}》`, time: c.time, read: false, view: 'comments' });
    });
    articles.filter(a => a.status === 'reviewing').forEach(a => {
      items.push({ id: 'a-' + a.id, tone: 'amber', icon: 'edit', title: '文章待审核',
        text: `《${a.title}》已提交审核`, time: a.updated, read: false, view: 'review' });
    });
    items.push({ id: 's-system', tone: 'blue', icon: 'info', title: '站点运行正常',
      text: '本周内容更新 8 篇，订阅者增长 12%。', time: '今天 08:00', read: true, view: 'analytics' });
    return items;
  }

  const notifIcons = {
    comment: '<path d="M21 15a4 4 0 0 1-4 4H8l-5 3V7a4 4 0 0 1 4-4h10a4 4 0 0 1 4 4Z"/>',
    edit: '<path d="M12 20h9M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>'
  };

  function renderNotifications() {
    const unread = notifications.filter(n => !n.read).length;
    $('#notifDot').hidden = unread === 0;
    $('#notifSubtitle').textContent = unread ? `${unread} 条未读消息` : '全部消息已读';
    $('#markAllReadBtn').disabled = unread === 0;
    const list = $('#notifList');
    list.innerHTML = notifications.length ? notifications.map(n => `
      <button class="notif-item ${n.read ? '' : 'is-unread'}" type="button" data-notif-id="${n.id}" data-notif-view="${n.view}">
        <span class="notif-ico nt-${n.tone}"><svg viewBox="0 0 24 24" aria-hidden="true">${notifIcons[n.icon] || notifIcons.info}</svg></span>
        <span class="notif-body"><strong>${escapeHtml(n.title)}</strong><span>${escapeHtml(n.text)}</span><small>${escapeHtml(n.time)}</small></span>
        ${n.read ? '' : '<span class="notif-unread" aria-label="未读"></span>'}
      </button>`).join('')
      : `<div class="tp-empty">暂无消息</div>`;
  }

  function setPopover(which) {
    openPopover = which;
    const notifPanel = $('#notificationPanel');
    const userPanel = $('#userMenuPanel');
    const sitePanel = $('#siteSwitchPanel');
    notifPanel.hidden = which !== 'notif';
    userPanel.hidden = which !== 'user';
    sitePanel.hidden = which !== 'site';
    $('#notificationToggle').setAttribute('aria-expanded', String(which === 'notif'));
    $('#userMenuToggle').setAttribute('aria-expanded', String(which === 'user'));
    $('#siteToggle').setAttribute('aria-expanded', String(which === 'site'));
  }

  function closePopover() { setPopover(null); }

  function initTopbar() {
    notifications = buildNotifications();
    renderNotifications();

    $('#notificationToggle').addEventListener('click', e => {
      e.stopPropagation();
      setPopover(openPopover === 'notif' ? null : 'notif');
    });
    $('#userMenuToggle').addEventListener('click', e => {
      e.stopPropagation();
      setPopover(openPopover === 'user' ? null : 'user');
    });
    // 阻止面板内点击冒泡到 document（避免立刻关闭）
    ['#notificationPanel', '#userMenuPanel', '#siteSwitchPanel'].forEach(sel => $(sel).addEventListener('click', e => e.stopPropagation()));
    document.addEventListener('click', () => { if (openPopover) closePopover(); });

    $('#markAllReadBtn').addEventListener('click', () => {
      notifications.forEach(n => { n.read = true; });
      renderNotifications();
      showNotice('已将所有消息标记为已读');
    });
    $('#viewAllNotifBtn').addEventListener('click', () => {
      closePopover();
      setView('review', true);
    });
    $('#notifList').addEventListener('click', e => {
      const item = e.target.closest('[data-notif-id]');
      if (!item) return;
      const n = notifications.find(x => x.id === item.dataset.notifId);
      if (n) { n.read = true; renderNotifications(); }
      closePopover();
      if (n && viewNames[n.view]) setView(n.view, true);
    });

    $('#userMenuPanel').addEventListener('click', e => {
      const btn = e.target.closest('[data-user-menu]');
      if (!btn) return;
      const action = btn.dataset.userMenu;
      closePopover();
      if (action === 'profile') openModal('profileModal');
      else if (action === 'settings') setView('settings', true);
      else if (action === 'logout') {
        openConfirm('退出登录', '确定要退出当前账号吗？', '演示环境不会真正结束会话。', () => showNotice('已退出登录（演示）'));
      }
    });
  }

  // ============ 站点选择器 ============
  function renderSiteList() {
    $('#siteSwitchList').innerHTML = SITES.map(site => {
      const current = site.id === currentSiteId;
      return `
        <button class="site-switch-item" type="button" role="menuitemradio" data-site-id="${site.id}"
          aria-checked="${current}" ${current ? 'aria-current="true"' : ''} tabindex="${current ? 0 : -1}">
          <span class="site-switch-mark tone-${site.tone}" aria-hidden="true">${escapeHtml(site.initial)}</span>
          <span class="site-switch-item-body">
            <span class="site-switch-item-name">${escapeHtml(site.name)}</span>
            <span class="site-switch-domain">${escapeHtml(site.domain)}</span>
          </span>
          <span class="site-switch-meta">
            <span class="site-switch-count">${site.articles.length} 篇</span>
            <span class="role-badge ${site.roleCls} site-switch-role">${escapeHtml(site.role)}</span>
            <svg class="site-switch-check" viewBox="0 0 24 24" aria-hidden="true"><path d="m5 12.5 4.5 4.5L19 7.5"/></svg>
          </span>
        </button>`;
    }).join('');
  }

  function updateSiteChrome() {
    const site = activeSite();
    const mark = $('#siteSwitchMark');
    mark.textContent = site.initial;
    mark.className = 'site-switch-mark tone-' + site.tone;
    $('#siteSwitchName').textContent = site.name;
    $('#siteToggle').setAttribute('aria-label', `切换站点，当前：${site.name}`);
    $('#crumbSiteName').textContent = site.name;
    $('#siteSwitchSubtitle').textContent = `当前管理「${site.name}」· 共 ${SITES.length} 个站点`;
    renderSiteList();
  }

  function focusCurrentSiteItem() {
    const item = $('#siteSwitchList .site-switch-item[aria-checked="true"]') || $('#siteSwitchList .site-switch-item');
    if (item) {
      $$('#siteSwitchList .site-switch-item').forEach(el => { el.tabIndex = el === item ? 0 : -1; });
      item.focus();
    }
  }

  function playSiteSwitchFade() {
    const main = $('#adminMain');
    main.classList.remove('site-switching');
    void main.offsetWidth; // 触发重排，保证连续切换时动画重新播放
    main.classList.add('site-switching');
    const clear = () => {
      main.classList.remove('site-switching');
      main.removeEventListener('animationend', onEnd);
    };
    const onEnd = e => { if (e.target === main && e.animationName === 'site-switch-fade') clear(); };
    main.addEventListener('animationend', onEnd);
    setTimeout(clear, 400); // 动画事件缺失时的兜底，避免 class 残留
  }

  function switchSite(id) {
    const next = SITES.find(s => s.id === id);
    if (!next) return;
    const changed = id !== currentSiteId;
    if (changed) {
      const prev = activeSite();
      // 保存本站在内存中的增删改（articles 可能被整体 filter 重新赋值）
      prev.articles = articles;
      prev.comments = comments;
      prev.subscribers = subscribers;
      currentSiteId = id;
      try { localStorage.setItem(SITE_KEY, currentSiteId); } catch (e) {}
      applySiteData(next);
      // 跨站点不残留上一站的临时操作状态
      state.articlePage = 1;
      state.reviewPage = 1;
      state.selectedArticles.clear();
    }
    closePopover();
    $('#siteToggle').focus();
    updateSiteChrome();
    notifications = buildNotifications();
    renderNotifications();
    renderView(state.view);
    if (changed) {
      showNotice(`已切换到「${next.name}」`);
      playSiteSwitchFade();
    }
  }

  function initSiteSwitcher() {
    // 恢复上次选择的站点（localStorage 键在模块加载时已读取并校验）
    applySiteData(activeSite());
    updateSiteChrome();

    $('#siteToggle').addEventListener('click', e => {
      e.stopPropagation();
      setPopover(openPopover === 'site' ? null : 'site');
      if (openPopover === 'site') focusCurrentSiteItem();
    });
    // 键盘打开：↑ / ↓ 均可，焦点落到当前项
    $('#siteToggle').addEventListener('keydown', e => {
      if (e.key !== 'ArrowDown' && e.key !== 'ArrowUp') return;
      e.preventDefault();
      if (openPopover !== 'site') setPopover('site');
      focusCurrentSiteItem();
    });

    $('#siteSwitchList').addEventListener('click', e => {
      const item = e.target.closest('[data-site-id]');
      if (item) switchSite(item.dataset.siteId);
    });
    // 方向键 / Home / End：roving tabindex 导航
    $('#siteSwitchList').addEventListener('keydown', e => {
      if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(e.key)) return;
      const items = $$('#siteSwitchList .site-switch-item');
      if (!items.length) return;
      e.preventDefault();
      const current = Math.max(0, items.indexOf(document.activeElement));
      let next = current;
      if (e.key === 'ArrowDown') next = (current + 1) % items.length;
      else if (e.key === 'ArrowUp') next = (current - 1 + items.length) % items.length;
      else if (e.key === 'Home') next = 0;
      else next = items.length - 1;
      items.forEach((el, i) => { el.tabIndex = i === next ? 0 : -1; });
      items[next].focus();
    });

    $('#siteManageBtn').addEventListener('click', () => {
      closePopover();
      openConfirm('管理站点', '演示环境暂不提供站点增删。正式版本可在此添加站点、配置域名与成员权限。', `当前已配置 ${SITES.length} 个站点`, () => showNotice('站点管理功能即将上线（演示）'));
    });
    document.addEventListener('keydown', e => {
      if (e.key === 'Escape' && openPopover === 'site') {
        e.stopPropagation();
        closePopover();
        $('#siteToggle').focus();
      }
    });
  }

  // ============ Media library ============
  let uploadQueue = []; // { name, file, type, size, src }
  let folderTone = 'blue';

  function getFilteredMedia() {
    let list = MEDIA_LIBRARY.slice();
    if (state.mediaFolder !== 'all') list = list.filter(m => m.folderId === state.mediaFolder);
    if (state.mediaType !== 'all') list = list.filter(m => m.type === state.mediaType);
    const q = state.mediaQuery.toLowerCase();
    if (q) list = list.filter(m => [m.name, m.file, folderName(m.folderId), typeLabel(m.type)]
      .some(v => (v || '').toLowerCase().includes(q)));
    const by = {
      new: (a, b) => (b.uploaded || '').localeCompare(a.uploaded || ''),
      old: (a, b) => (a.uploaded || '').localeCompare(b.uploaded || ''),
      name: (a, b) => a.file.localeCompare(b.file, 'zh-CN'),
      size: (a, b) => b.size - a.size
    };
    return list.sort(by[state.mediaSort] || by.new);
  }

  function mediaThumb(m, cls = '') {
    if (m.src && (m.type === 'image' || m.type === 'vector')) {
      return `<img src="${m.src}" alt="${escapeHtml(m.name)}" loading="lazy" class="${cls}">`;
    }
    const icons = {
      video: '<path d="m10 8 6 4-6 4V8Z"/><rect x="3" y="5" width="18" height="14" rx="2"/>',
      document: '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8Z"/><path d="M14 3v5h5M9 13h6M9 17h6"/>',
      other: '<rect x="4" y="4" width="16" height="16" rx="2"/><path d="M8 12h8"/>'
    };
    return `<span class="ml-file-icon ml-icon-${m.type} ${cls}" aria-hidden="true"><svg viewBox="0 0 24 24">${icons[m.type] || icons.other}</svg></span>`;
  }

  function renderMedia() {
    // 统计
    const totalSize = MEDIA_LIBRARY.reduce((s, m) => s + (m.size || 0), 0);
    $('#mediaStats').innerHTML = `
      <div class="ml-stat"><span class="ml-stat-ico ml-stat-ico-coral"><svg viewBox="0 0 24 24"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/></svg></span><div><b>${MEDIA_LIBRARY.length}</b><span>全部素材</span></div></div>
      <div class="ml-stat"><span class="ml-stat-ico ml-stat-ico-blue"><svg viewBox="0 0 24 24"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/></svg></span><div><b>${mediaFolders.length}</b><span>文件夹</span></div></div>
      <div class="ml-stat"><span class="ml-stat-ico ml-stat-ico-amber"><svg viewBox="0 0 24 24"><path d="M4 7h16v13H4zM8 7V4h8v3"/></svg></span><div><b>${formatSize(totalSize)}</b><span>占用空间</span></div></div>`;

    // 筛选控件
    $('#mediaFolderSelect').innerHTML = `<option value="all">全部文件夹</option>` +
      mediaFolders.map(f => `<option value="${f.id}" ${state.mediaFolder === f.id ? 'selected' : ''}>${escapeHtml(f.name)}</option>`).join('');
    $('#mediaTypeSelect').innerHTML = MEDIA_TYPES.map(t => `<option value="${t.id}" ${state.mediaType === t.id ? 'selected' : ''}>${t.label}</option>`).join('');
    $('#mediaTypeChips').innerHTML = MEDIA_TYPES.map(t => {
      const n = t.id === 'all' ? MEDIA_LIBRARY.length : MEDIA_LIBRARY.filter(m => m.type === t.id).length;
      return `<button class="filter-chip ${state.mediaType === t.id ? 'is-active' : ''}" type="button" data-media-type="${t.id}" aria-pressed="${state.mediaType === t.id}">${t.label}<span>${n}</span></button>`;
    }).join('');
    $('#mediaSearch').value = state.mediaQuery;
    $('#mediaSortSelect').value = state.mediaSort;
    $$('.ml-view-btn').forEach(b => {
      const active = b.dataset.mediaView === state.mediaView;
      b.classList.toggle('is-active', active);
      b.setAttribute('aria-pressed', String(active));
    });

    // 文件夹侧栏
    $('#mediaFolderList').innerHTML = [
      `<button class="ml-folder-item ${state.mediaFolder === 'all' ? 'is-active' : ''}" type="button" data-folder="all"><span class="ml-folder-ico ml-tone-slate"><svg viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 9h18"/></svg></span><span class="ml-folder-name">全部文件</span><span class="ml-folder-count">${MEDIA_LIBRARY.length}</span></button>`,
      ...mediaFolders.map(f => {
        const count = MEDIA_LIBRARY.filter(m => m.folderId === f.id).length;
        return `<div class="ml-folder-row ${state.mediaFolder === f.id ? 'is-active' : ''}">
          <button class="ml-folder-item" type="button" data-folder="${f.id}"><span class="ml-folder-ico ml-tone-${f.tone}"><svg viewBox="0 0 24 24"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/></svg></span><span class="ml-folder-name">${escapeHtml(f.name)}</span><span class="ml-folder-count">${count}</span></button>
          <span class="ml-folder-actions"><button class="icon-action" type="button" data-folder-action="rename" data-id="${f.id}" aria-label="重命名 ${escapeHtml(f.name)}" title="重命名"><svg viewBox="0 0 24 24"><path d="M12 20h9M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg></button>${f.builtin ? '' : `<button class="icon-action is-danger" type="button" data-folder-action="delete" data-id="${f.id}" aria-label="删除 ${escapeHtml(f.name)}" title="删除"><svg viewBox="0 0 24 24"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6"/></svg></button>`}</span>
        </div>`;
      }).join('')
    ].join('');

    // 标题与计数
    $('#mediaCurrentFolder').textContent = state.mediaFolder === 'all' ? '全部文件' : folderName(state.mediaFolder);
    const list = getFilteredMedia();
    $('#mediaCountNote').textContent = `共 ${list.length} 个素材` + (list.length !== MEDIA_LIBRARY.length ? `（总计 ${MEDIA_LIBRARY.length}）` : '');

    const isGallery = state.mediaView === 'gallery';
    $('#mediaGallery').hidden = !isGallery;
    $('#mediaListWrap').hidden = isGallery;
    if (isGallery) renderMediaGallery(list);
    else renderMediaList(list);
  }

  function renderMediaGallery(list) {
    const el = $('#mediaGallery');
    if (!list.length) { el.innerHTML = mediaEmptyState(); return; }
    el.innerHTML = list.map(m => `
      <article class="ml-card" role="listitem" data-media-src="${m.src || m.file}" tabindex="0">
        <div class="ml-card-thumb">${mediaThumb(m)}<span class="ml-type-badge ml-badge-${m.type}">${typeLabel(m.type)}</span></div>
        <div class="ml-card-body"><strong title="${escapeHtml(m.name)}">${escapeHtml(m.name)}</strong><small>${escapeHtml(m.file)}</small>
          <div class="ml-card-meta"><span>${escapeHtml(folderName(m.folderId))}</span><span>${formatSize(m.size)}</span></div></div>
        <div class="ml-card-actions">
          <button class="icon-action" type="button" data-file-action="move" data-id="${m.file}" aria-label="移动 ${escapeHtml(m.name)}" title="移动到文件夹"><svg viewBox="0 0 24 24"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/><path d="M12 11v5M9.5 13.5 12 16l2.5-2.5"/></svg></button>
          <button class="icon-action is-danger" type="button" data-file-action="delete" data-id="${m.file}" aria-label="删除 ${escapeHtml(m.name)}" title="删除"><svg viewBox="0 0 24 24"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6"/></svg></button>
        </div>
      </article>`).join('');
  }

  function renderMediaList(list) {
    const body = $('#mediaListBody');
    if (!list.length) {
      body.innerHTML = `<tr class="empty-row"><td colspan="7">${mediaEmptyState()}</td></tr>`;
      return;
    }
    body.innerHTML = list.map(m => `
      <tr>
        <td class="cell-preview">${mediaThumb(m, 'ml-thumb-sm')}</td>
        <td class="cell-name"><strong>${escapeHtml(m.name)}</strong><small>${escapeHtml(m.file)}</small></td>
        <td class="cell-type"><span class="ml-type-badge ml-badge-${m.type}">${typeLabel(m.type)}</span></td>
        <td class="cell-folder" data-label="文件夹">${escapeHtml(folderName(m.folderId))}</td>
        <td class="cell-size" data-label="大小">${formatSize(m.size)}</td>
        <td class="cell-date" data-label="上传">${m.uploaded}</td>
        <td class="cell-actions">
          <button class="icon-action" type="button" data-file-action="move" data-id="${m.file}" aria-label="移动 ${escapeHtml(m.name)}" title="移动到文件夹"><svg viewBox="0 0 24 24"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/><path d="M12 11v5M9.5 13.5 12 16l2.5-2.5"/></svg></button>
          <button class="icon-action is-danger" type="button" data-file-action="delete" data-id="${m.file}" aria-label="删除 ${escapeHtml(m.name)}" title="删除"><svg viewBox="0 0 24 24"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6"/></svg></button>
        </td>
      </tr>`).join('');
  }

  function mediaEmptyState() {
    return `<div class="ml-empty"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/></svg><strong>没有匹配的素材</strong><span>试试调整搜索词、类型或文件夹筛选</span></div>`;
  }

  // ---- 文件夹 CRUD ----
  function openFolderModal(id) {
    const editing = !!id;
    const f = editing ? folderById(id) : null;
    if (editing && !f) return;
    $('#folderModalTitle').textContent = editing ? '重命名文件夹' : '新建文件夹';
    $('#folderModalSubtitle').textContent = editing ? `正在编辑「${f.name}」` : '用文件夹归类媒体素材';
    $('#folderEditId').value = editing ? f.id : '';
    $('#folderNameInput').value = editing ? f.name : '';
    $('#folderFormError').hidden = true;
    folderTone = editing ? f.tone : 'blue';
    $$('#folderTonePicker button').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tone === folderTone)));
    openModal('folderModal');
  }

  function saveFolder() {
    const name = $('#folderNameInput').value.trim();
    const id = $('#folderEditId').value;
    if (!name) { showFormError('#folderFormError', '请填写文件夹名称', '#folderNameInput'); return; }
    if (mediaFolders.some(f => f.name === name && f.id !== id)) { showFormError('#folderFormError', '该文件夹名称已存在', '#folderNameInput'); return; }
    if (id) {
      Object.assign(folderById(id), { name, tone: folderTone });
      showNotice(`文件夹已重命名为「${name}」`);
    } else {
      mediaFolders.push({ id: 'f-' + Date.now(), name, tone: folderTone, builtin: false });
      showNotice(`已创建文件夹「${name}」`);
    }
    closeModal('folderModal');
    renderMedia();
  }

  function deleteFolder(id) {
    const f = folderById(id);
    if (!f || f.builtin) { showNotice('内置文件夹不可删除'); return; }
    const count = MEDIA_LIBRARY.filter(m => m.folderId === id).length;
    openConfirm('删除文件夹', `确定删除「${f.name}」吗？`, count ? `其中 ${count} 个素材将移至「未分类」，不会删除。` : '该文件夹当前为空。', () => {
      MEDIA_LIBRARY.forEach(m => { if (m.folderId === id) m.folderId = 'uncategorized'; });
      mediaFolders.splice(mediaFolders.indexOf(f), 1);
      if (state.mediaFolder === id) state.mediaFolder = 'all';
      renderMedia();
      showNotice(`文件夹「${f.name}」已删除`);
    });
  }

  function openMoveModal(file) {
    const m = MEDIA_LIBRARY.find(x => x.file === file);
    if (!m) return;
    $('#moveFileId').value = file;
    $('#moveFileNote').textContent = `将「${m.name}」移动到：`;
    $('#moveFolderList').innerHTML = mediaFolders.map(f => `
      <button class="move-folder-item ${f.id === m.folderId ? 'is-active' : ''}" type="button" role="radio"
        aria-checked="${f.id === m.folderId}" data-move-folder="${f.id}" data-current="${f.id === m.folderId}">
        <span class="ml-folder-ico ml-tone-${f.tone}"><svg viewBox="0 0 24 24"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/></svg></span>
        <span>${escapeHtml(f.name)}</span>${f.id === m.folderId ? '<small>当前</small>' : ''}
      </button>`).join('');
    openModal('moveModal');
  }

  function confirmMove() {
    const file = $('#moveFileId').value;
    const active = $('#moveFolderList .move-folder-item.is-active');
    if (!active) { showNotice('请先选择目标文件夹'); return; }
    const m = MEDIA_LIBRARY.find(x => x.file === file);
    const folderId = active.dataset.moveFolder;
    if (!m || !folderById(folderId)) return;
    m.folderId = folderId;
    closeModal('moveModal');
    renderMedia();
    showNotice(`「${m.name}」已移至「${folderName(folderId)}」`);
  }

  function deleteFile(file) {
    const m = MEDIA_LIBRARY.find(x => x.file === file);
    if (!m) return;
    openConfirm('删除素材', `确定删除「${m.name}」吗？`, '此操作仅在当前演示会话中生效。', () => {
      MEDIA_LIBRARY.splice(MEDIA_LIBRARY.indexOf(m), 1);
      if (picker.selected === m.src) { picker.selected = null; updatePickerFooter(); }
      renderMedia();
      showNotice(`素材「${m.name}」已删除`);
    });
  }

  // ---- 上传 ----
  function openUploadModal(folderId) {
    $('#uploadFolderSelect').innerHTML = mediaFolders.map(f =>
      `<option value="${f.id}" ${f.id === (folderId || (state.mediaFolder !== 'all' ? state.mediaFolder : 'uncategorized')) ? 'selected' : ''}>${escapeHtml(f.name)}</option>`).join('');
    uploadQueue = [];
    $('#uploadFileInput').value = '';
    $('#uploadFormError').hidden = true;
    renderUploadQueue();
    openModal('uploadModal');
  }

  function addUploadFiles(fileList) {
    Array.from(fileList).forEach(file => {
      const type = detectFileType(file.name);
      const src = (type === 'image' || type === 'vector') ? URL.createObjectURL(file) : '';
      uploadQueue.push({ name: file.name, file, type, size: Math.max(1, Math.round(file.size / 1024)), src });
    });
    renderUploadQueue();
  }

  function renderUploadQueue() {
    $('#uploadConfirmBtn').disabled = uploadQueue.length === 0;
    $('#uploadNote').textContent = uploadQueue.length
      ? `已选择 ${uploadQueue.length} 个文件，合计 ${formatSize(uploadQueue.reduce((s, f) => s + f.size, 0))}`
      : '演示环境：文件仅在本次会话中保留。';
    $('#uploadList').innerHTML = uploadQueue.map((f, i) => `
      <div class="upload-item">
        <span class="upload-thumb">${f.src ? `<img src="${f.src}" alt="">` : `<span class="ml-file-icon ml-icon-${f.type}"><svg viewBox="0 0 24 24"><path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8Z"/><path d="M14 3v5h5"/></svg></span>`}</span>
        <span class="upload-info"><strong title="${escapeHtml(f.name)}">${escapeHtml(f.name)}</strong><small>${typeLabel(f.type)} · ${formatSize(f.size)}</small></span>
        <button class="icon-action is-danger" type="button" data-upload-remove="${i}" aria-label="移除 ${escapeHtml(f.name)}"><svg viewBox="0 0 24 24"><path d="M18 6 6 18M6 6l12 12"/></svg></button>
      </div>`).join('');
  }

  function confirmUpload() {
    if (!uploadQueue.length) return;
    const folderId = $('#uploadFolderSelect').value;
    const today = new Date().toISOString().slice(0, 10);
    uploadQueue.forEach(f => {
      const base = f.name.replace(/\.[^.]+$/, '');
      MEDIA_LIBRARY.unshift({ src: f.src, name: base, file: f.name, folderId, type: f.type, size: f.size, uploaded: today });
    });
    const n = uploadQueue.length;
    showNotice(`已上传 ${n} 个文件到「${folderName(folderId)}」`);
    uploadQueue = [];
    closeModal('uploadModal');
    renderMedia();
  }

  // ============ Media picker (shared by cover + body) ============
  const picker = { mode: 'cover', selected: null, query: '', group: 'all', opener: null };

  function openMediaPicker(mode, opener) {
    picker.mode = mode;
    picker.opener = opener || null;
    picker.selected = mode === 'cover' ? state.selectedCover : null;
    picker.query = '';
    picker.group = 'all';
    $('#mpSearch').value = '';
    $('#mpGroupFilter').innerHTML = `<button class="filter-chip is-active" type="button" data-group="all">全部</button>` +
      mediaFolders.map(f => `<button class="filter-chip" type="button" data-group="${f.id}">${escapeHtml(f.name)}</button>`).join('');
    $('#mpTitle').textContent = mode === 'cover' ? '选择文章封面' : '插入图片到正文';
    $('#mpSubtitle').textContent = mode === 'cover'
      ? '从媒体库中挑选一张图片作为封面'
      : '选择图片后将以 Markdown 形式插入到光标位置';
    $('#mediaPicker').hidden = false;
    document.body.style.overflow = 'hidden';
    renderPickerGrid();
    updatePickerFooter();
    setTimeout(() => $('#mpSearch').focus(), 30);
  }

  function closeMediaPicker() {
    $('#mediaPicker').hidden = true;
    document.body.style.overflow = '';
    if (picker.opener && document.contains(picker.opener)) picker.opener.focus();
    picker.opener = null;
  }

  function getPickerItems() {
    return MEDIA_LIBRARY.filter(m => {
      if (m.type !== 'image' && m.type !== 'vector') return false;
      if (picker.group !== 'all' && m.folderId !== picker.group) return false;
      if (picker.query) {
        const q = picker.query.toLowerCase();
        if (!m.name.toLowerCase().includes(q) && !m.file.toLowerCase().includes(q)
          && !folderName(m.folderId).toLowerCase().includes(q)) return false;
      }
      return true;
    });
  }

  function renderPickerGrid() {
    const items = getPickerItems();
    $('#mpGrid').innerHTML = items.length ? items.map(m => `
      <button class="mp-card ${m.src === picker.selected ? 'is-selected' : ''}" type="button" data-media-src="${m.src}"
        role="option" aria-selected="${m.src === picker.selected}" data-group="${m.folderId}">
        <img src="${m.src}" alt="${m.name}" loading="lazy">
        <span class="mp-card-check" aria-hidden="true">✓</span>
        <span class="mp-card-info"><strong>${m.file}</strong><small>${folderName(m.folderId)}</small></span>
      </button>`).join('')
      : `<div class="mp-empty">没有匹配的素材，换个关键词试试</div>`;
  }

  function updatePickerFooter() {
    const note = $('#mpSelectionNote');
    const confirm = $('#mpConfirm');
    if (picker.selected) {
      const meta = mediaBySrc(picker.selected);
      note.innerHTML = `已选择：<strong>${escapeHtml(meta ? meta.file : '')}</strong>`;
      confirm.disabled = false;
    } else {
      note.textContent = '尚未选择素材';
      confirm.disabled = true;
    }
  }

  function selectPickerItem(src) {
    picker.selected = src;
    $$('#mpGrid .mp-card').forEach(card => {
      const isSel = card.dataset.mediaSrc === src;
      card.classList.toggle('is-selected', isSel);
      card.setAttribute('aria-selected', String(isSel));
    });
    updatePickerFooter();
  }

  function confirmPicker() {
    if (!picker.selected) return;
    const meta = mediaBySrc(picker.selected);
    if (picker.mode === 'cover') {
      state.selectedCover = picker.selected;
      renderCoverPreview();
      showNotice('封面已从媒体库更新');
    } else if (picker.mode === 'body') {
      const body = $('#editorBody');
      const snippet = `![${meta.name}](${meta.src})`;
      const start = body.selectionStart ?? body.value.length;
      const end = body.selectionEnd ?? body.value.length;
      const before = body.value.slice(0, start);
      const after = body.value.slice(end);
      // 规范化为恰好一个空行：去掉贴着光标的多余换行，再补两个换行
      const lead = before ? before.replace(/\n*$/, '') + '\n\n' : '';
      const tail = after ? '\n\n' + after.replace(/^\n*/, '') : '';
      body.value = lead + snippet + tail;
      const caret = (lead + snippet).length;
      body.focus();
      body.setSelectionRange(caret, caret);
      showNotice('图片已插入正文');
    }
    closeMediaPicker();
  }

  // ============ Comments ============
  function renderComments() {
    $$('#commentFilter .filter-chip').forEach(b => b.classList.toggle('is-active', b.dataset.status === state.commentFilter));
    const list = state.commentFilter === 'all' ? comments : comments.filter(c => c.status === state.commentFilter);
    $('#commentList').innerHTML = list.length ? list.map(c => `
      <div class="comment-item">
        <span class="user-avatar avatar-${c.tone}">${c.initials}</span>
        <div class="comment-body"><strong>${escapeHtml(c.name)}</strong> ${statusPill(c.status)}
          <p>${escapeHtml(c.text)}</p>
          <span class="comment-on">评论于 <strong>${escapeHtml(c.on)}</strong> · ${c.time}</span>
        </div>
        <div class="comment-actions">
          ${c.status !== 'approved' ? `<button class="text-action" type="button" data-comment-action="approve" data-id="${c.id}">通过</button>` : ''}
          ${c.status !== 'spam' ? `<button class="text-action" type="button" data-comment-action="spam" data-id="${c.id}">标为垃圾</button>` : ''}
          <button class="text-action is-danger" type="button" data-comment-action="delete" data-id="${c.id}">删除</button>
        </div>
      </div>`).join('') : `<div class="empty-state"><strong>暂无评论</strong>该分类下没有评论记录</div>`;
    $('#navCommentCount').textContent = comments.filter(c => c.status === 'pending').length;
  }

  // ============ Taxonomy ============
  function renderTaxonomy() {
    $('#categoryList').innerHTML = Object.entries(categoryMeta).map(([name, meta]) => {
      const count = articles.filter(a => a.category === name).length;
      return `<div class="category-row"><span class="cat-swatch" style="background:${meta.swatch}"></span><strong>${name}</strong><small>${count} 篇文章</small></div>`;
    }).join('');
    const tagColors = ['tag-coral', 'tag-blue', 'tag-green', 'tag-amber', 'tag-coral'];
    $('#tagCloudAdmin').innerHTML = allTagCounts.map(([name, count], i) => `<span class="admin-tag"><span class="tag ${tagColors[i % tagColors.length]}">${escapeHtml(name)}</span><b>${count}</b></span>`).join('');
  }

  // ============ Users & RBAC ============
  const TONES = ['coral', 'amber', 'blue', 'green'];
  let pendingConfirm = null;
  let modalReturnFocus = null;
  let roleTone = 'blue';

  function getFilteredUsers() {
    let list = users.slice();
    const q = state.userQuery.toLowerCase();
    if (q) list = list.filter(u => (u.name + ' ' + u.email + ' ' + (u.focus || '')).toLowerCase().includes(q));
    if (state.userRoleFilter !== 'all') list = list.filter(u => u.roleIds.includes(state.userRoleFilter));
    if (state.userStatusFilter !== 'all') list = list.filter(u => u.status === state.userStatusFilter);
    if (state.userTypeFilter !== 'all') list = list.filter(u => u.type === state.userTypeFilter);
    return list;
  }

  function roleBadge(id) {
    const r = roleById(id);
    return r ? `<span class="role-badge role-${r.tone}">${escapeHtml(r.name)}</span>` : '';
  }

  function renderUserStats() {
    const active = users.filter(u => u.status === 'active').length;
    const staff = users.filter(u => u.type === 'staff').length;
    const member = users.filter(u => u.type === 'member').length;
    const stats = [
      { label: '用户总数', value: users.length, tone: 'total', icon: '<path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/>' },
      { label: '团队成员', value: staff, tone: 'staff', icon: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="m16 11 2 2 4-4"/>' },
      { label: '注册用户', value: member, tone: 'member', icon: '<path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>' },
      { label: '正常 / 停用', value: `${active} / ${users.length - active}`, tone: 'active', icon: '<path d="M22 11.1V12a10 10 0 1 1-5.9-9.1"/><path d="m9 11 3 3L22 4"/>' }
    ];
    $('#userStats').innerHTML = stats.map(s => `
      <div class="user-stat"><span class="user-stat-icon stat-${s.tone}"><svg viewBox="0 0 24 24" aria-hidden="true">${s.icon}</svg></span>
        <div><strong>${s.value}</strong><span>${s.label}</span></div></div>`).join('');
  }

  function renderRoleFilter() {
    const sel = $('#userRoleFilter');
    const cur = sel.value || 'all';
    sel.innerHTML = '<option value="all">全部角色</option>' + roles.map(r => `<option value="${r.id}">${escapeHtml(r.name)}</option>`).join('');
    sel.value = roles.some(r => r.id === cur) ? cur : 'all';
    state.userRoleFilter = sel.value;
  }

  function renderUserTable() {
    const list = getFilteredUsers();
    $('#userListCount').textContent = list.length;
    $('#usersFoot').textContent = `显示 ${list.length} / ${users.length} 位用户`;
    $('#usersEmpty').hidden = list.length > 0;
    $('#usersBody').innerHTML = list.map(u => `
      <tr>
        <td class="cell-user" data-label="用户"><div class="table-cell-user"><span class="user-avatar avatar-${u.tone}">${escapeHtml(u.initials || u.name[0])}</span><div><strong>${escapeHtml(u.name)}</strong><small>${escapeHtml(u.email)}</small></div></div></td>
        <td class="cell-roles" data-label="角色"><div class="role-badges">${u.roleIds.length ? u.roleIds.map(roleBadge).join('') : '<span class="meta">—</span>'}</div></td>
        <td class="cell-type" data-label="类型"><span class="type-tag type-${u.type}">${u.type === 'staff' ? '团队成员' : '注册用户'}</span></td>
        <td class="cell-focus meta" data-label="关注领域">${escapeHtml(u.focus || '—')}</td>
        <td class="cell-followers meta" data-label="关注者">${u.type === 'staff' ? u.followers.toLocaleString() : '—'}</td>
        <td class="cell-joined meta" data-label="加入时间">${u.joined}</td>
        <td class="cell-status" data-label="状态"><div class="status-cell"><button class="status-switch ${u.status === 'active' ? 'is-on' : ''}" type="button" role="switch" aria-checked="${u.status === 'active'}" aria-label="${escapeHtml(u.name)} 的账号状态" data-user-action="toggle" data-id="${u.id}"><span></span></button><span class="status-text">${u.status === 'active' ? '正常' : '停用'}</span></div></td>
        <td class="cell-actions col-actions">
          <button class="icon-action action-assign" type="button" data-user-action="assign" data-id="${u.id}" aria-label="为 ${escapeHtml(u.name)} 分配角色" title="分配角色"><svg viewBox="0 0 24 24"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M19 8v6M22 11h-6"/></svg></button>
          <button class="icon-action" type="button" data-user-action="edit" data-id="${u.id}" aria-label="编辑 ${escapeHtml(u.name)}" title="编辑"><svg viewBox="0 0 24 24"><path d="M12 20h9M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg></button>
          <button class="icon-action is-danger" type="button" data-user-action="delete" data-id="${u.id}" aria-label="删除 ${escapeHtml(u.name)}" title="删除"><svg viewBox="0 0 24 24"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6"/></svg></button>
        </td>
      </tr>`).join('');
  }

  function renderRoleList() {
    $('#roleTabCount').textContent = roles.length;
    if (!roles.some(r => r.id === state.selectedRoleId)) state.selectedRoleId = roles.length ? roles[0].id : '';
    $('#roleList').innerHTML = roles.map(r => {
      const count = users.filter(u => u.roleIds.includes(r.id)).length;
      const active = state.selectedRoleId === r.id;
      return `<button class="rbac-role-item ${active ? 'is-selected' : ''}" type="button" role="option" aria-selected="${active}" data-role-id="${r.id}">
        <span class="rbac-role-dot role-${r.tone}"></span>
        <span class="rbac-role-item-main"><strong>${escapeHtml(r.name)}</strong><small>${count} 位成员 · ${r.permissions.length} 项权限</small></span>
        ${r.builtin ? '<span class="role-builtin">内置</span>' : '<svg class="rbac-role-chevron" viewBox="0 0 24 24" aria-hidden="true"><path d="m9 18 6-6-6-6"/></svg>'}
      </button>`;
    }).join('');
  }

  function renderRoleDetail() {
    const r = roleById(state.selectedRoleId);
    const detail = $('#roleDetail');
    if (!r) { detail.innerHTML = '<div class="rbac-empty">请选择一个角色查看权限配置。</div>'; return; }
    const locked = r.id === 'superadmin';
    const memberCount = users.filter(u => u.roleIds.includes(r.id)).length;
    const groupsHtml = PERMISSION_GROUPS.map(g => {
      const selectedInGroup = g.perms.filter(p => r.permissions.includes(p.id)).length;
      const allChecked = selectedInGroup === g.perms.length;
      return `<section class="rbac-perm-group">
        <div class="rbac-group-head">
          <div><h3>${escapeHtml(g.name)}</h3><p>${escapeHtml(g.hint)} · 已启用 ${selectedInGroup}/${g.perms.length}</p></div>
          ${locked ? '' : `<button class="rbac-group-toggle" type="button" data-group-toggle="${g.id}" aria-pressed="${allChecked}">${allChecked ? '取消全选' : '全选'}</button>`}
        </div>
        <div class="rbac-perm-grid">${g.perms.map(p => {
          const checked = r.permissions.includes(p.id);
          return `<label class="rbac-perm-row ${locked ? 'is-locked' : ''}">
            <span class="rbac-perm-info"><strong>${escapeHtml(p.name)}</strong><small>${escapeHtml(p.desc)}</small></span>
            <input type="checkbox" data-role-id="${r.id}" data-perm-id="${p.id}" ${checked ? 'checked' : ''} ${locked ? 'disabled' : ''} aria-label="${escapeHtml(r.name)}：${escapeHtml(p.name)}">
            <span class="rbac-switch" aria-hidden="true"></span>
          </label>`;
        }).join('')}</div>
      </section>`;
    }).join('');
    detail.innerHTML = `
      <div class="rbac-detail-head">
        <div class="rbac-detail-title">
          <span class="role-badge role-${r.tone}">${escapeHtml(r.name)}</span>
          ${r.builtin ? '<span class="role-builtin">内置角色</span>' : ''}
        </div>
        <div class="rbac-detail-actions">
          <button class="text-action" type="button" data-role-action="edit" data-id="${r.id}">编辑角色</button>
          ${r.builtin ? '' : `<button class="text-action is-danger" type="button" data-role-action="delete" data-id="${r.id}">删除</button>`}
        </div>
      </div>
      <p class="rbac-detail-desc">${escapeHtml(r.desc || '暂无角色说明')}</p>
      <div class="rbac-detail-meta"><span><b>${memberCount}</b> 位成员</span><span><b>${r.permissions.length}</b> / ${ALL_PERMISSIONS.length} 项权限</span></div>
      ${locked ? '<p class="rbac-lock-note">超级管理员始终拥有全部权限，无法修改。</p>' : '<p class="rbac-tip">点击开关即可授权或取消权限，修改即时生效。</p>'}
      <div class="rbac-perm-groups">${groupsHtml}</div>`;
  }

  function renderRoleMatrix() { renderRoleList(); renderRoleDetail(); }

  function renderUsers() {
    renderUserStats();
    renderRoleFilter();
    renderUserTable();
    renderRoleMatrix();
  }

  function setUserTab(tab) {
    const isList = tab !== 'roles';
    state.userTab = isList ? 'list' : 'roles';
    $('#userListPanel').hidden = !isList;
    $('#roleMatrixPanel').hidden = isList;
    $$('.admin-tab').forEach(b => {
      const active = b.dataset.userTab === state.userTab;
      b.classList.toggle('is-active', active);
      b.setAttribute('aria-selected', String(active));
    });
  }

  // ---- 弹窗通用 ----
  function openModal(id) {
    modalReturnFocus = document.activeElement;
    const el = $('#' + id);
    el.hidden = false;
    requestAnimationFrame(() => {
      const first = el.querySelector('input:not([type="hidden"]):not([disabled]), select, button:not([data-close-modal])');
      if (first) first.focus();
    });
  }
  function closeModal(id) {
    $('#' + id).hidden = true;
    if (modalReturnFocus && typeof modalReturnFocus.focus === 'function') modalReturnFocus.focus();
    modalReturnFocus = null;
  }
  function openConfirm(title, desc, note, onConfirm) {
    $('#confirmTitle').textContent = title;
    $('#confirmDesc').textContent = desc;
    $('#confirmNote').textContent = note || '';
    pendingConfirm = onConfirm;
    openModal('confirmModal');
  }
  function showFormError(selector, msg, inputSelector) {
    const err = $(selector);
    err.textContent = msg;
    err.hidden = false;
    const input = $(inputSelector);
    if (input) input.focus();
  }

  // ---- 用户：新增 / 编辑 / 删除 / 启停 ----
  function openUserModal(id) {
    const editing = !!id;
    const u = editing ? users.find(x => x.id === id) : null;
    if (editing && !u) return;
    $('#userModalTitle').textContent = editing ? '编辑用户' : '新增用户';
    $('#userModalSubtitle').textContent = editing ? `正在编辑「${u.name}」的资料与角色` : '填写用户信息并分配角色';
    $('#userEditId').value = editing ? u.id : '';
    $('#userEditName').value = editing ? u.name : '';
    $('#userEditEmail').value = editing ? u.email : '';
    $('#userEditFocus').value = editing && u.focus !== '—' ? (u.focus || '') : '';
    $('#userEditType').value = editing ? u.type : 'member';
    $('#userEditStatus').value = editing ? u.status : 'active';
    $('#userFormError').hidden = true;
    const selected = editing ? u.roleIds.slice() : ['reader'];
    $('#userRoleChecks').innerHTML = roles.map(r => `
      <label class="role-check ${selected.includes(r.id) ? 'is-checked' : ''}">
        <input type="checkbox" value="${r.id}" ${selected.includes(r.id) ? 'checked' : ''}>
        <span class="role-badge role-${r.tone}">${escapeHtml(r.name)}</span>
        <small>${escapeHtml(r.desc || '')}</small>
      </label>`).join('');
    openModal('userModal');
  }

  function saveUser() {
    const id = $('#userEditId').value;
    const name = $('#userEditName').value.trim();
    const email = $('#userEditEmail').value.trim();
    if (!name) { showFormError('#userFormError', '请填写用户姓名', '#userEditName'); return; }
    if (!email) { showFormError('#userFormError', '请填写邮箱地址', '#userEditEmail'); return; }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) { showFormError('#userFormError', '请输入有效的邮箱地址', '#userEditEmail'); return; }
    if (users.some(u => u.email.toLowerCase() === email.toLowerCase() && u.id !== id)) { showFormError('#userFormError', '该邮箱已被其他用户使用', '#userEditEmail'); return; }
    const roleIds = $$('#userRoleChecks input:checked').map(i => i.value);
    if (!roleIds.length) { showFormError('#userFormError', '请至少为该用户选择一个角色', '#userRoleChecks'); return; }
    const payload = {
      name, email, focus: $('#userEditFocus').value.trim() || '—',
      type: $('#userEditType').value, status: $('#userEditStatus').value, roleIds
    };
    if (id) {
      const u = users.find(x => x.id === id);
      Object.assign(u, payload);
      if (u.initials !== name[0]) u.initials = name[0];
      showNotice(`已更新用户「${name}」`);
    } else {
      users.unshift(Object.assign({
        id: 'u-' + Date.now(), initials: name[0], tone: TONES[users.length % TONES.length],
        followers: 0, favorites: 0, history: 0,
        joined: new Date().toISOString().slice(0, 10), lastActive: '刚刚'
      }, payload));
      showNotice(`已新增用户「${name}」`);
    }
    closeModal('userModal');
    renderUsers();
  }

  function deleteUser(id) {
    const u = users.find(x => x.id === id);
    if (!u) return;
    openConfirm('删除用户', `确定要删除用户「${u.name}」吗？`, '该用户的账号及角色分配将被移除，此操作无法撤销。', () => {
      users = users.filter(x => x.id !== id);
      showNotice(`已删除用户「${u.name}」`);
      renderUsers();
    });
  }

  function toggleUserStatus(id) {
    const u = users.find(x => x.id === id);
    if (!u) return;
    u.status = u.status === 'active' ? 'inactive' : 'active';
    showNotice(`已${u.status === 'active' ? '启用' : '停用'}用户「${u.name}」`);
    renderUserStats();
    renderUserTable();
  }

  // ---- 角色：新增 / 编辑 / 删除 / 权限切换 ----
  function openRoleModal(id) {
    const editing = !!id;
    const r = editing ? roleById(id) : null;
    if (editing && !r) return;
    $('#roleModalTitle').textContent = editing ? '编辑角色' : '新建角色';
    $('#roleModalSubtitle').textContent = editing ? `正在编辑「${r.name}」的权限` : '创建角色并勾选所需权限';
    $('#roleEditId').value = editing ? r.id : '';
    $('#roleEditName').value = editing ? r.name : '';
    $('#roleEditCode').value = editing ? r.code : '';
    $('#roleEditDesc').value = editing ? (r.desc || '') : '';
    $('#roleFormError').hidden = true;
    roleTone = editing ? r.tone : 'blue';
    $$('#roleTonePicker button').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tone === roleTone)));
    const selected = editing ? r.permissions.slice() : [];
    const locked = editing && r.id === 'superadmin';
    $('#rolePermChecks').innerHTML = `
      ${locked ? `<div class="perm-lock-note"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/></svg><span>超级管理员始终拥有全部权限，此项不可修改。</span></div>` : ''}
      ${PERMISSION_GROUPS.map(g => {
        const count = g.perms.filter(p => selected.includes(p.id)).length;
        const all = count === g.perms.length;
        return `<section class="perm-group-block" data-group="${g.id}">
          <div class="perm-group-head">
            <div class="perm-group-heading"><h3>${escapeHtml(g.name)}</h3><p>${escapeHtml(g.hint)}</p></div>
            <div class="perm-group-tools"><span class="perm-group-count">${count}/${g.perms.length}</span>${locked ? '' : `<button class="perm-group-toggle" type="button" data-perm-group-toggle="${g.id}" aria-pressed="${all}">${all ? '取消全选' : '全选'}</button>`}</div>
          </div>
          <div class="perm-check-grid">${g.perms.map(p => `
            <label class="perm-check ${selected.includes(p.id) ? 'is-checked' : ''} ${locked ? 'is-locked' : ''}">
              <input type="checkbox" value="${p.id}" ${selected.includes(p.id) ? 'checked' : ''} ${locked ? 'disabled' : ''}>
              <span class="perm-check-text"><strong>${escapeHtml(p.name)}</strong><small>${escapeHtml(p.desc)}</small></span>
            </label>`).join('')}</div>
        </section>`;
      }).join('')}`;
    updateRolePermCount(locked);
    openModal('roleModal');
  }

  function updateRolePermCount(locked = false) {
    const total = ALL_PERMISSIONS.length;
    const count = $$('#rolePermChecks input:checked').length;
    $('#rolePermCount').textContent = locked
      ? `全部 ${total} 项（已锁定）`
      : `已选 ${count} / ${total} 项`;
    $$('#rolePermChecks .perm-group-block').forEach(block => {
      const boxes = $$('input', block);
      const on = boxes.filter(b => b.checked).length;
      $('.perm-group-count', block).textContent = `${on}/${boxes.length}`;
      const btn = $('.perm-group-toggle', block);
      if (btn) {
        const all = on === boxes.length;
        btn.textContent = all ? '取消全选' : '全选';
        btn.setAttribute('aria-pressed', String(all));
      }
    });
  }

  function toggleRolePermGroup(groupId) {
    const group = PERMISSION_GROUPS.find(g => g.id === groupId);
    if (!group) return;
    const block = $(`#rolePermChecks .perm-group-block[data-group="${groupId}"]`);
    if (!block) return;
    const boxes = $$('input', block);
    const selectAll = boxes.some(b => !b.checked);
    boxes.forEach(b => {
      b.checked = selectAll;
      b.closest('.perm-check').classList.toggle('is-checked', selectAll);
    });
    updateRolePermCount();
  }

  function saveRole() {
    const id = $('#roleEditId').value;
    const name = $('#roleEditName').value.trim();
    const code = $('#roleEditCode').value.trim().toLowerCase().replace(/[^a-z0-9-]/g, '-').replace(/^-+|-+$/g, '');
    if (!name) { showFormError('#roleFormError', '请填写角色名称', '#roleEditName'); return; }
    if (!code) { showFormError('#roleFormError', '请填写角色标识（英文小写）', '#roleEditCode'); return; }
    if (roles.some(r => r.code === code && r.id !== id)) { showFormError('#roleFormError', '该角色标识已存在', '#roleEditCode'); return; }
    const permissions = id === 'superadmin' ? ALL_PERMISSIONS.slice() : $$('#rolePermChecks input:checked').map(i => i.value);
    const payload = { name, code, desc: $('#roleEditDesc').value.trim(), tone: roleTone, permissions };
    if (id) {
      Object.assign(roleById(id), payload);
      showNotice(`已更新角色「${name}」`);
    } else {
      roles.push(Object.assign({ id: 'r-' + Date.now(), builtin: false }, payload));
      showNotice(`已新建角色「${name}」`);
    }
    closeModal('roleModal');
    renderUsers();
  }

  function deleteRole(id) {
    const r = roleById(id);
    if (!r || r.builtin) return;
    const affected = users.filter(u => u.roleIds.includes(id)).length;
    openConfirm('删除角色', `确定要删除角色「${r.name}」吗？`,
      affected ? `有 ${affected} 位用户持有该角色，删除后其角色分配将被移除。` : '此操作无法撤销。', () => {
        roles = roles.filter(x => x.id !== id);
        users.forEach(u => { u.roleIds = u.roleIds.filter(rid => rid !== id); });
        if (state.selectedRoleId === id) state.selectedRoleId = roles[0] ? roles[0].id : '';
        showNotice(`已删除角色「${r.name}」`);
        renderUsers();
      });
  }

  function togglePermission(roleId, permId, checked) {
    const r = roleById(roleId);
    if (!r || r.id === 'superadmin') return;
    if (checked && !r.permissions.includes(permId)) r.permissions.push(permId);
    else if (!checked) r.permissions = r.permissions.filter(p => p !== permId);
    showNotice(`已${checked ? '授予' : '移除'}「${r.name}」的「${permissionName(permId)}」权限`);
    renderRoleList();
    renderRoleDetail();
  }

  function togglePermissionGroup(groupId) {
    const r = roleById(state.selectedRoleId);
    if (!r || r.id === 'superadmin') return;
    const g = PERMISSION_GROUPS.find(x => x.id === groupId);
    if (!g) return;
    const allChecked = g.perms.every(p => r.permissions.includes(p.id));
    g.perms.forEach(p => {
      if (allChecked) r.permissions = r.permissions.filter(x => x !== p.id);
      else if (!r.permissions.includes(p.id)) r.permissions.push(p.id);
    });
    showNotice(`已${allChecked ? '取消' : '启用'}「${r.name}」的「${g.name}」整组权限`);
    renderRoleList();
    renderRoleDetail();
  }

  // ---- 用户：快捷分配角色 ----
  function openAssignRoleModal(userId) {
    const u = users.find(x => x.id === userId);
    if (!u) return;
    $('#assignRoleModal').dataset.userId = userId;
    $('#assignRoleTitle').textContent = '分配角色';
    $('#assignRoleSubtitle').textContent = '为该用户选择角色，可多选';
    $('#assignUserChip').innerHTML = `<span class="user-avatar avatar-${u.tone}">${escapeHtml(u.initials || u.name[0])}</span><div><strong>${escapeHtml(u.name)}</strong><small>${escapeHtml(u.email)}</small></div>`;
    const selected = u.roleIds.slice();
    $('#assignRoleChecks').innerHTML = roles.map(r => `
      <label class="role-check ${selected.includes(r.id) ? 'is-checked' : ''}">
        <input type="checkbox" value="${r.id}" ${selected.includes(r.id) ? 'checked' : ''}>
        <span class="role-badge role-${r.tone}">${escapeHtml(r.name)}</span>
        <small>${escapeHtml(r.desc || '')}</small>
      </label>`).join('');
    openModal('assignRoleModal');
  }

  function saveAssignRoles() {
    const u = users.find(x => x.id === $('#assignRoleModal').dataset.userId);
    if (!u) { closeModal('assignRoleModal'); return; }
    const roleIds = $$('#assignRoleChecks input:checked').map(i => i.value);
    if (!roleIds.length) { showNotice('请至少选择一个角色'); return; }
    u.roleIds = roleIds;
    showNotice(`已更新「${u.name}」的角色分配`);
    closeModal('assignRoleModal');
    renderUsers();
  }

  function initUserEvents() {
    $$('.admin-tab').forEach(b => b.addEventListener('click', () => setUserTab(b.dataset.userTab)));
    $('#goRoleMatrixBtn').addEventListener('click', () => {
      setUserTab('roles');
      $('#roleMatrixPanel').scrollIntoView({ behavior: 'smooth', block: 'start' });
    });

    $('#addUserBtn').addEventListener('click', () => openUserModal());
    $('#userSearch').addEventListener('input', e => { state.userQuery = e.target.value.trim(); renderUserTable(); });
    $('#userRoleFilter').addEventListener('change', e => { state.userRoleFilter = e.target.value; renderUserTable(); });
    $('#userStatusFilter').addEventListener('change', e => { state.userStatusFilter = e.target.value; renderUserTable(); });
    $('#userTypeFilter').addEventListener('change', e => { state.userTypeFilter = e.target.value; renderUserTable(); });

    $('#usersBody').addEventListener('click', e => {
      const btn = e.target.closest('[data-user-action]');
      if (!btn) return;
      if (btn.dataset.userAction === 'edit') openUserModal(btn.dataset.id);
      else if (btn.dataset.userAction === 'delete') deleteUser(btn.dataset.id);
      else if (btn.dataset.userAction === 'toggle') toggleUserStatus(btn.dataset.id);
      else if (btn.dataset.userAction === 'assign') openAssignRoleModal(btn.dataset.id);
    });
    $('#saveUserBtn').addEventListener('click', saveUser);
    $('#userRoleChecks').addEventListener('change', e => {
      const label = e.target.closest('.role-check');
      if (label) label.classList.toggle('is-checked', e.target.checked);
    });

    // 快捷分配角色
    $('#assignRoleChecks').addEventListener('change', e => {
      const label = e.target.closest('.role-check');
      if (label) label.classList.toggle('is-checked', e.target.checked);
    });
    $('#saveAssignRoleBtn').addEventListener('click', saveAssignRoles);

    // 角色列表（主从）
    $('#addRoleBtn').addEventListener('click', () => openRoleModal());
    $('#roleList').addEventListener('click', e => {
      const item = e.target.closest('[data-role-id]');
      if (!item) return;
      state.selectedRoleId = item.dataset.roleId;
      renderRoleList();
      renderRoleDetail();
    });
    $('#roleDetail').addEventListener('click', e => {
      const editBtn = e.target.closest('[data-role-action="edit"]');
      if (editBtn) { openRoleModal(editBtn.dataset.id); return; }
      const delBtn = e.target.closest('[data-role-action="delete"]');
      if (delBtn) { deleteRole(delBtn.dataset.id); return; }
      const groupBtn = e.target.closest('[data-group-toggle]');
      if (groupBtn) { togglePermissionGroup(groupBtn.dataset.groupToggle); return; }
    });
    $('#roleDetail').addEventListener('change', e => {
      const chk = e.target.closest('input[type="checkbox"][data-role-id][data-perm-id]');
      if (chk) togglePermission(chk.dataset.roleId, chk.dataset.permId, chk.checked);
    });
    $('#roleTonePicker').addEventListener('click', e => {
      const b = e.target.closest('[data-tone]');
      if (!b) return;
      roleTone = b.dataset.tone;
      $$('#roleTonePicker button').forEach(x => x.setAttribute('aria-pressed', String(x === b)));
    });
    $('#rolePermChecks').addEventListener('change', e => {
      const label = e.target.closest('.perm-check');
      if (label) label.classList.toggle('is-checked', e.target.checked);
      updateRolePermCount();
    });
    $('#rolePermChecks').addEventListener('click', e => {
      const btn = e.target.closest('[data-perm-group-toggle]');
      if (btn) toggleRolePermGroup(btn.dataset.permGroupToggle);
    });
    $('#saveRoleBtn').addEventListener('click', saveRole);

    $('#confirmCancelBtn').addEventListener('click', () => { pendingConfirm = null; closeModal('confirmModal'); });
    $('#confirmDeleteBtn').addEventListener('click', () => {
      if (typeof pendingConfirm === 'function') pendingConfirm();
      pendingConfirm = null;
      closeModal('confirmModal');
    });

    const modalIdFor = key => ({ user: 'userModal', role: 'roleModal', assignRole: 'assignRoleModal', folder: 'folderModal', upload: 'uploadModal', move: 'moveModal', profile: 'profileModal' }[key]);
    $$('[data-close-modal]').forEach(b => b.addEventListener('click', () => {
      const id = modalIdFor(b.dataset.closeModal);
      if (id) closeModal(id);
    }));
    $$('.um-backdrop').forEach(backdrop => backdrop.addEventListener('click', e => {
      if (e.target === backdrop) {
        if (backdrop.id === 'confirmModal') pendingConfirm = null;
        closeModal(backdrop.id);
      }
    }));
    document.addEventListener('keydown', e => {
      if (e.key !== 'Escape') return;
      if (openPopover) { closePopover(); return; }
      if (!$('#userModal').hidden) closeModal('userModal');
      else if (!$('#assignRoleModal').hidden) closeModal('assignRoleModal');
      else if (!$('#roleModal').hidden) closeModal('roleModal');
      else if (!$('#folderModal').hidden) closeModal('folderModal');
      else if (!$('#moveModal').hidden) closeModal('moveModal');
      else if (!$('#uploadModal').hidden) closeModal('uploadModal');
      else if (!$('#profileModal').hidden) closeModal('profileModal');
      else if (!$('#confirmModal').hidden) { pendingConfirm = null; closeModal('confirmModal'); }
    });
  }

  // ============ Subscribers ============
  function renderSubscribers() {
    const active = subscribers.filter(s => s.active).length;
    const topicCount = {};
    subscribers.forEach(s => { if (s.active) topicCount[s.topic] = (topicCount[s.topic] || 0) + 1; });
    $('#subscribeStats').innerHTML = `
      <div class="sub-stat"><strong>${active}</strong><span>活跃订阅者</span></div>
      <div class="sub-stat"><strong>${subscribers.length - active}</strong><span>已退订</span></div>
      ${Object.entries(topicCount).map(([t, c]) => `<div class="sub-stat"><strong>${c}</strong><span>${t}</span></div>`).join('')}`;
    $('#subscribersBody').innerHTML = subscribers.map(s => `
      <tr><td class="meta">${s.email}</td><td><span class="tag ${categoryMeta[s.topic].tag}">${s.topic}</span></td>
      <td>${s.freq}</td><td class="meta">${s.time}</td><td>${statusPill(s.active ? 'active' : 'inactive')}</td></tr>`).join('');
  }

  // ============ Analytics ============
  function renderAnalytics() {
    const topTag = allTagCounts[0];
    $('#statTopTag').textContent = topTag ? topTag[0] : '—';
    const sources = [
      ['搜索引擎', 42, 'var(--accent)'], ['直接访问', 28, 'var(--blue-ink)'],
      ['社交媒体', 19, 'var(--mint-ink)'], ['外部推荐', 11, 'var(--apricot-ink)']
    ];
    $('#trafficSources').innerHTML = sources.map(s => `
      <div class="bar-item"><div class="bar-item-top"><span>${s[0]}</span><strong>${s[1]}%</strong></div><div class="bar-track"><div class="bar-fill" style="width:${s[1]}%;background:${s[2]}"></div></div></div>`).join('');
    $('#topArticles').innerHTML = articles.filter(a => a.status === 'published').sort((a, b) => b.views - a.views).slice(0, 5).map(a => `
      <li><span class="rank">${articles.filter(x => x.status === 'published').sort((x, y) => y.views - x.views).findIndex(x => x.id === a.id) + 1}</span><span class="title">${escapeHtml(a.title)}</span><span class="views">${a.views.toLocaleString()}</span></li>`).join('');
  }

  // ============ Settings ============
  function renderSettings() {
    // theme buttons are synced by initTheme.apply; nothing else to hydrate for now
  }

  // ============ 树形菜单（父节点展开/收起，叶子仍走原路由） ============
  // 展开态键：{"workbench":true,"content":true,"audience":false,"system":true}
  // 首次访问 / 非法 JSON / 字段缺失一律回退「全展开」，与主题、站点键互不干扰
  function readExpandedState() {
    const keys = $$('.sidebar-nav .nav-group-toggle').map(t => t.dataset.group).filter(Boolean);
    const map = {};
    keys.forEach(key => { map[key] = true; });
    let stored = null;
    try { stored = localStorage.getItem(NAV_EXPANDED_KEY); } catch (e) { stored = null; }
    if (!stored) return map;
    try {
      const parsed = JSON.parse(stored);
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return map;
      if (keys.some(key => typeof parsed[key] !== 'boolean')) return map;
      keys.forEach(key => { map[key] = parsed[key]; });
    } catch (e) { /* 非法 JSON 安全回退全展开 */ }
    return map;
  }

  function writeExpandedState(map) {
    try { localStorage.setItem(NAV_EXPANDED_KEY, JSON.stringify(map)); } catch (e) {}
  }

  function groupOf(toggle) {
    return toggle ? document.getElementById(toggle.getAttribute('aria-controls')) : null;
  }

  function isGroupExpanded(toggle) {
    return toggle.getAttribute('aria-expanded') === 'true';
  }

  // 折叠前若焦点在将被隐藏的子树内，先把焦点移回父 toggle，避免焦点丢失到 body
  function setGroupExpanded(toggle, expanded, persist) {
    if (!toggle) return;
    const group = groupOf(toggle);
    if (!expanded && group && group.contains(document.activeElement)) toggle.focus();
    toggle.classList.toggle('is-expanded', expanded);
    toggle.setAttribute('aria-expanded', String(expanded));
    if (group) group.hidden = !expanded;
    if (persist) {
      const map = readExpandedState();
      map[toggle.dataset.group] = expanded;
      writeExpandedState(map);
    }
  }

  // 当前视图所在父节点强制展开（初始化与每次 setView 都执行，覆盖持久化状态）
  function ensureParentExpanded(view) {
    const leaf = $('.sidebar-nav .nav-item[data-view="' + view + '"]');
    const group = leaf && leaf.closest('.nav-tree-group');
    if (!group) return;
    const toggle = $('.nav-group-toggle[aria-controls="' + group.id + '"]');
    if (toggle && !isGroupExpanded(toggle)) setGroupExpanded(toggle, true, true);
  }

  // 提醒点从现有 DOM 派生，不新增任何计数逻辑
  function refreshGroupReminders() {
    $$('.sidebar-nav .nav-group-toggle').forEach(toggle => {
      const group = groupOf(toggle);
      if (!group) return;
      const pending = $$('.nav-count-dot', group).some(dot => (parseInt(dot.textContent, 10) || 0) > 0);
      toggle.classList.toggle('has-reminder', pending);
    });
  }

  // 设完 .nav-item.is-active 后同步父节点的 has-active、强制展开与提醒点
  function syncNavTree(view) {
    $$('.sidebar-nav .nav-group-toggle').forEach(toggle => {
      const group = groupOf(toggle);
      toggle.classList.toggle('has-active', !!(group && $('.nav-item.is-active', group)));
    });
    ensureParentExpanded(view);
    refreshGroupReminders();
  }

  // 方向键在「当前可见」的导航控件间移动；→ 进子级，← 回父级或收起父级
  function onNavKeydown(e) {
    const el = e.target;
    if (!el || !el.classList) return;
    const isToggle = el.classList.contains('nav-group-toggle');
    const isLeaf = el.classList.contains('nav-item') && !!el.closest('.sidebar-nav');
    if (!isToggle && !isLeaf) return;

    const visibleControls = () => $$('.sidebar-nav .nav-group-toggle, .sidebar-nav .nav-item')
      .filter(node => node.offsetParent !== null);

    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault();
      const list = visibleControls();
      const idx = list.indexOf(el);
      if (idx < 0) return;
      const next = e.key === 'ArrowDown'
        ? list[(idx + 1) % list.length]
        : list[(idx - 1 + list.length) % list.length];
      if (next) next.focus();
      return;
    }
    if (e.key === 'ArrowRight') {
      if (!isToggle) return;
      e.preventDefault();
      const group = groupOf(el);
      if (!isGroupExpanded(el)) setGroupExpanded(el, true, true);
      const first = group && $('.nav-item', group);
      if (first && first.offsetParent !== null) first.focus();
      return;
    }
    if (e.key === 'ArrowLeft') {
      e.preventDefault();
      if (isLeaf) {
        const group = el.closest('.nav-tree-group');
        const toggle = group && $('.nav-group-toggle[aria-controls="' + group.id + '"]');
        if (toggle) toggle.focus();
      } else if (isGroupExpanded(el)) {
        setGroupExpanded(el, false, true);
      }
      return;
    }
    if (e.key === ' ' || e.key === 'Spacebar') {
      if (!isToggle) return;
      e.preventDefault(); // 防页面滚动
      // 手动切换；spaceGuard 用于吞掉原生 keyup click，避免重复切换
      el.dataset.spaceGuard = '1';
      setGroupExpanded(el, !isGroupExpanded(el), true);
    }
    // Enter 交给 button 原生 click 处理
  }

  function initTreeNav() {
    const expanded = readExpandedState();
    $$('.sidebar-nav .nav-group-toggle').forEach(toggle => {
      const group = groupOf(toggle);
      const open = expanded[toggle.dataset.group] !== false;
      toggle.classList.toggle('is-expanded', open);
      toggle.setAttribute('aria-expanded', String(open));
      if (group) group.hidden = !open;

      toggle.addEventListener('click', () => {
        const app = $('#adminApp');
        // 收起 rail 下点父图标：先展开侧栏，并把该组设为展开（不反切为收起）
        if (app.classList.contains('is-collapsed') && window.innerWidth > 980) {
          app.classList.remove('is-collapsed');
          $('#sidebarToggle').setAttribute('aria-expanded', 'true');
          setGroupExpanded(toggle, true, true);
          return;
        }
        if (toggle.dataset.spaceGuard) { delete toggle.dataset.spaceGuard; return; }
        setGroupExpanded(toggle, !isGroupExpanded(toggle), true);
      });
    });

    // 初始化时按 hash 对应视图强制展开一次（setView 随后会再兜底一次）
    const hashView = location.hash.replace(/^#/, '') || 'overview';
    ensureParentExpanded(viewNames[hashView] ? hashView : 'overview');
    refreshGroupReminders();

    document.addEventListener('keydown', onNavKeydown);
    document.addEventListener('keyup', e => {
      if (e.key !== ' ' && e.key !== 'Spacebar') return;
      // 等 keyup 的原生 click 派发完再清理守卫，保证下一次鼠标点击正常
      setTimeout(() => {
        $$('.nav-group-toggle[data-space-guard]').forEach(t => { delete t.dataset.spaceGuard; });
      }, 0);
    });
  }

  // ============ Sidebar / Nav ============
  function closeMobileNav() {
    $('#adminApp').classList.remove('is-mobile-open');
    $('#adminOverlay').hidden = true;
    $('#sidebarToggle').setAttribute('aria-expanded', 'false');
  }

  function initNav() {
    // 树形菜单：父 button 无 data-view，不会被下面的路由绑定误捕获
    initTreeNav();

    // 只绑定真正用于导航的链接/按钮，避免把 admin-view 容器本身也绑定进去
    $$('a[data-view], button[data-view]').forEach(el => {
      el.addEventListener('click', e => {
        const view = el.dataset.view;
        if (!view) return;
        e.preventDefault();
        setView(view, true);
      });
    });

    $('#sidebarToggle').addEventListener('click', () => {
      const app = $('#adminApp');
      if (window.innerWidth <= 980) {
        const open = !app.classList.contains('is-mobile-open');
        app.classList.toggle('is-mobile-open', open);
        $('#adminOverlay').hidden = !open;
        $('#sidebarToggle').setAttribute('aria-expanded', String(open));
      } else {
        const collapsed = app.classList.toggle('is-collapsed');
        $('#sidebarToggle').setAttribute('aria-expanded', String(!collapsed));
      }
    });
    $('#adminOverlay').addEventListener('click', closeMobileNav);
    document.addEventListener('keydown', e => { if (e.key === 'Escape') closeMobileNav(); });

    // ⌘/Ctrl + K focus global search
    document.addEventListener('keydown', e => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        const search = $('#globalSearch');
        if (search.offsetParent !== null) search.focus();
        else { setView('articles', true); $('#articleSearch').focus(); }
      }
    });

    window.addEventListener('hashchange', () => {
      const view = location.hash.replace(/^#/, '') || 'overview';
      if (viewNames[view]) setView(view, false);
    });
  }

  // ============ Event wiring ============
  function initEvents() {
    // Article filters / search / sort
    $('#articleStatusFilter').addEventListener('click', e => {
      const b = e.target.closest('[data-status]');
      if (!b) return;
      state.articleFilter = b.dataset.status;
      state.articlePage = 1;
      renderArticles();
    });
    $('#articleSearch').addEventListener('input', e => { state.articleQuery = e.target.value.trim(); state.articlePage = 1; renderArticles(); });
    $('#articleSort').addEventListener('change', e => { state.articleSort = e.target.value; renderArticles(); });

    // Review queue
    $('#reviewFilter').addEventListener('click', e => {
      const b = e.target.closest('[data-status]');
      if (!b) return;
      state.reviewFilter = b.dataset.status;
      state.reviewPage = 1;
      renderReview();
    });
    $('#reviewSearch').addEventListener('input', e => { state.reviewQuery = e.target.value.trim(); state.reviewPage = 1; renderReview(); });
    $('#reviewPagination').addEventListener('click', e => {
      const num = e.target.closest('[data-go-page]');
      const dir = e.target.closest('[data-page-dir]');
      if (num) state.reviewPage = Number(num.dataset.goPage);
      else if (dir) state.reviewPage += Number(dir.dataset.pageDir);
      else return;
      renderReview();
    });
    $('#reviewList').addEventListener('click', e => {
      const btn = e.target.closest('[data-review-action]');
      if (!btn) return;
      handleReviewAction(btn.dataset.reviewAction, btn.dataset.id);
    });
    $('#articlesPagination').addEventListener('click', e => {
      const num = e.target.closest('[data-go-page]');
      const dir = e.target.closest('[data-page-dir]');
      if (num) state.articlePage = Number(num.dataset.goPage);
      else if (dir) state.articlePage += Number(dir.dataset.pageDir);
      else return;
      renderArticles();
    });
    const selectAll = checked => {
      const pageItems = getFilteredArticles().slice((state.articlePage - 1) * state.pageSize, state.articlePage * state.pageSize);
      pageItems.forEach(a => checked ? state.selectedArticles.add(a.id) : state.selectedArticles.delete(a.id));
      renderArticles();
    };
    $('#selectAllArticles').addEventListener('change', e => selectAll(e.target.checked));
    $('#selectAllArticlesMobile').addEventListener('change', e => selectAll(e.target.checked));
    $('#articlesBody').addEventListener('change', e => {
      const chk = e.target.closest('.row-check');
      if (!chk) return;
      chk.checked ? state.selectedArticles.add(chk.dataset.id) : state.selectedArticles.delete(chk.dataset.id);
      updateBulkBar();
    });
    $('#articlesBody').addEventListener('click', e => {
      const btn = e.target.closest('[data-article-action]');
      if (!btn) return;
      if (btn.dataset.articleAction === 'delete') deleteArticles([btn.dataset.id]);
      else if (btn.dataset.articleAction === 'edit') showNotice('编辑功能已在「新建文章」中演示');
    });
    $('#view-articles .panel').addEventListener('click', e => {
      if (e.target.closest('#bulkClear')) { state.selectedArticles.clear(); renderArticles(); }
      if (e.target.closest('#bulkDelete')) deleteArticles(Array.from(state.selectedArticles));
    });

    // Comments
    $('#commentFilter').addEventListener('click', e => {
      const b = e.target.closest('[data-status]');
      if (!b) return;
      state.commentFilter = b.dataset.status;
      renderComments();
    });
    $('#commentList').addEventListener('click', e => {
      const btn = e.target.closest('[data-comment-action]');
      if (!btn) return;
      const c = comments.find(x => x.id === Number(btn.dataset.id));
      if (!c) return;
      const action = btn.dataset.commentAction;
      if (action === 'approve') { c.status = 'approved'; showNotice('评论已通过'); }
      else if (action === 'spam') { c.status = 'spam'; showNotice('已标记为垃圾评论'); }
      else if (action === 'delete') { comments.splice(comments.indexOf(c), 1); showNotice('评论已删除'); }
      renderComments();
    });

    // Editor
    $('#addTagBtn').addEventListener('click', addEditorTag);
    $('#editorTagInput').addEventListener('keydown', e => { if (e.key === 'Enter') { e.preventDefault(); addEditorTag(); } });
    $('#editorTags').addEventListener('click', e => {
      const btn = e.target.closest('[data-remove-tag]');
      if (!btn) return;
      state.editorTags.splice(Number(btn.dataset.removeTag), 1);
      renderEditorTags();
    });
    $('#pickCoverBtn').addEventListener('click', e => openMediaPicker('cover', e.currentTarget));
    $('#insertImageBtn').addEventListener('click', e => openMediaPicker('body', e.currentTarget));
    $('#previewArticle').addEventListener('click', () => showNotice('预览功能需接入完整编辑器后开放'));
    $('#publishArticle').addEventListener('click', () => {
      const title = $('#editorTitle').value.trim();
      if (!title) { showNotice('请先填写文章标题'); $('#editorTitle').focus(); return; }
      const status = $('#editorStatus').value;
      articles.unshift({
        id: 'm' + Date.now(), title,
        category: $('#editorCategory').value, author: $('#editorAuthor').value,
        status, views: 0, image: state.selectedCover,
        updated: new Date().toISOString().slice(0, 10),
        submittedAt: status === 'reviewing' ? new Date().toISOString().slice(0, 10) : '',
        rejectReason: ''
      });
      $('#editorTitle').value = ''; $('#editorSummary').value = ''; $('#editorBody').value = '';
      state.editorTags = []; renderEditorTags();
      const note = { published: '文章已发布', draft: '文章已保存为草稿', reviewing: '文章已提交审核' }[status] || '已保存';
      showNotice(note);
      setView('articles', true);
    });

    // Media library
    $('#newFolderBtn').addEventListener('click', () => openFolderModal());
    $('#newFolderIconBtn').addEventListener('click', () => openFolderModal());
    $('#saveFolderBtn').addEventListener('click', saveFolder);
    $('#folderTonePicker').addEventListener('click', e => {
      const b = e.target.closest('[data-tone]');
      if (!b) return;
      folderTone = b.dataset.tone;
      $$('#folderTonePicker button').forEach(x => x.setAttribute('aria-pressed', String(x === b)));
    });
    $('#mediaFolderList').addEventListener('click', e => {
      const action = e.target.closest('[data-folder-action]');
      if (action) {
        if (action.dataset.folderAction === 'rename') openFolderModal(action.dataset.id);
        else if (action.dataset.folderAction === 'delete') deleteFolder(action.dataset.id);
        return;
      }
      const item = e.target.closest('[data-folder]');
      if (item) { state.mediaFolder = item.dataset.folder; renderMedia(); }
    });
    $('#mediaFolderSelect').addEventListener('change', e => { state.mediaFolder = e.target.value; renderMedia(); });
    $('#mediaTypeSelect').addEventListener('change', e => { state.mediaType = e.target.value; renderMedia(); });
    $('#mediaTypeChips').addEventListener('click', e => {
      const chip = e.target.closest('[data-media-type]');
      if (!chip) return;
      state.mediaType = chip.dataset.mediaType;
      renderMedia();
    });
    $('#mediaSortSelect').addEventListener('change', e => { state.mediaSort = e.target.value; renderMedia(); });
    $('#mediaSearch').addEventListener('input', e => { state.mediaQuery = e.target.value.trim(); renderMedia(); });
    $$('.ml-view-btn').forEach(b => b.addEventListener('click', () => { state.mediaView = b.dataset.mediaView; renderMedia(); }));

    const fileActionHandler = e => {
      const btn = e.target.closest('[data-file-action]');
      if (!btn) return;
      if (btn.dataset.fileAction === 'delete') deleteFile(btn.dataset.id);
      else if (btn.dataset.fileAction === 'move') openMoveModal(btn.dataset.id);
    };
    $('#mediaGallery').addEventListener('click', fileActionHandler);
    $('#mediaListBody').addEventListener('click', fileActionHandler);

    // 上传
    $('#uploadMediaBtn').addEventListener('click', () => openUploadModal());
    $('#uploadDropzone').addEventListener('click', () => $('#uploadFileInput').click());
    $('#uploadDropzone').addEventListener('keydown', e => {
      if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); $('#uploadFileInput').click(); }
    });
    $('#uploadFileInput').addEventListener('change', e => addUploadFiles(e.target.files));
    ['dragenter', 'dragover'].forEach(type => $('#uploadDropzone').addEventListener(type, e => {
      e.preventDefault(); $('#uploadDropzone').classList.add('is-dragover');
    }));
    ['dragleave', 'drop'].forEach(type => $('#uploadDropzone').addEventListener(type, e => {
      e.preventDefault(); $('#uploadDropzone').classList.remove('is-dragover');
    }));
    $('#uploadDropzone').addEventListener('drop', e => {
      if (e.dataTransfer && e.dataTransfer.files.length) addUploadFiles(e.dataTransfer.files);
    });
    $('#uploadList').addEventListener('click', e => {
      const btn = e.target.closest('[data-upload-remove]');
      if (!btn) return;
      uploadQueue.splice(Number(btn.dataset.uploadRemove), 1);
      renderUploadQueue();
    });
    $('#uploadConfirmBtn').addEventListener('click', confirmUpload);

    // 移动素材
    $('#moveFolderList').addEventListener('click', e => {
      const item = e.target.closest('[data-move-folder]');
      if (!item) return;
      $$('#moveFolderList .move-folder-item').forEach(x => {
        x.classList.toggle('is-active', x === item);
        x.setAttribute('aria-checked', String(x === item));
      });
    });
    $('#moveConfirmBtn').addEventListener('click', confirmMove);

    // Media picker
    $('#mpClose').addEventListener('click', closeMediaPicker);
    $('#mpCancel').addEventListener('click', closeMediaPicker);
    $('#mpConfirm').addEventListener('click', confirmPicker);
    $('#mediaPicker').addEventListener('click', e => { if (e.target.id === 'mediaPicker') closeMediaPicker(); });
    $('#mpSearch').addEventListener('input', e => { picker.query = e.target.value.trim(); renderPickerGrid(); });
    $('#mpGroupFilter').addEventListener('click', e => {
      const b = e.target.closest('[data-group]');
      if (!b) return;
      picker.group = b.dataset.group;
      $$('#mpGroupFilter .filter-chip').forEach(x => x.classList.toggle('is-active', x === b));
      renderPickerGrid();
    });
    $('#mpGrid').addEventListener('click', e => {
      const card = e.target.closest('[data-media-src]');
      if (card) selectPickerItem(card.dataset.mediaSrc);
    });
    document.addEventListener('keydown', e => {
      if (e.key === 'Escape' && !$('#mediaPicker').hidden) closeMediaPicker();
    });

    // Settings
    $('#saveSettings').addEventListener('click', () => showNotice('站点设置已保存'));
    $('#settingPageSize').addEventListener('change', e => { state.pageSize = Number(e.target.value); state.articlePage = 1; });

    // Global search
    $('#globalSearch').addEventListener('input', e => {
      if (!e.target.value.trim()) return;
      state.articleQuery = e.target.value.trim();
      state.articleFilter = 'all';
      state.articlePage = 1;
      setView('articles', true);
      $('#articleSearch').value = state.articleQuery;
    });

    // Users & RBAC
    initUserEvents();
  }

  function init() {
    initTheme();
    initNav();
    // 先恢复站点数据，通知与后续渲染都基于“当前站点”
    initSiteSwitcher();
    initTopbar();
    initEvents();
    const view = location.hash.replace(/^#/, '') || 'overview';
    setView(viewNames[view] ? view : 'overview', false);
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();

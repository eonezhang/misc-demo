export interface ShowcaseArticle {
  id: string;
  slug: string;
  title: string;
  category: string;
  summary: string;
  image: string;
  time: string;
  hot: number;
  readMinutes: number;
}

export interface CarouselSlide {
  id: string;
  slug: string;
  title: string;
  category: string;
  summary: string;
  image: string;
  meta: string;
}

export interface TopicItem {
  name: string;
  updateText: string;
  tone: 'coral' | 'blue' | 'green' | 'amber';
}

export const TOPICS: TopicItem[] = [
  { name: '城市漫游', updateText: '12 篇更新 · 9 篇深度', tone: 'amber' },
  { name: '文化现场', updateText: '18 篇更新 · 14 篇深度', tone: 'coral' },
  { name: '科技观察', updateText: '15 篇更新 · 11 篇深度', tone: 'blue' },
  { name: '生活方式', updateText: '20 篇更新 · 16 篇深度', tone: 'green' },
];

export const CAROUSEL_SLIDES: CarouselSlide[] = [
  {
    id: 'c1',
    slug: 'three-minute-deep-reading',
    title: '给注意力一个安静的位置：三分钟开始一次深度阅读',
    category: '生活方式',
    summary: '从放下手机到进入状态，用三个小步骤重新找回专注感，让阅读重新变得轻盈。',
    image: '/assets/images/slide-focus-1794800750.svg',
    meta: '生活方式 · 8 分钟阅读 · 420 次阅读',
  },
  {
    id: 'c2',
    slug: 'aimless-city-walk',
    title: '在熟悉街道发现新细节：一次两小时的无目的散步',
    category: '城市漫游',
    summary: '不设目的地，只跟着光线和声音走，城市会给出一些平时不会留意的答案。',
    image: '/assets/images/slide-city-1794800750.svg',
    meta: '城市漫游 · 6 分钟阅读 · 380 次阅读',
  },
  {
    id: 'c3',
    slug: 'four-principles-weekend-rest',
    title: '把留白写进日程：让周末真正休息的四个原则',
    category: '生活方式',
    summary: '少安排一件事，多留出一段时间。休息也可以被认真设计，而不是被填满。',
    image: '/assets/images/slide-weekend-1794800750.svg',
    meta: '生活方式 · 10 分钟阅读 · 512 次阅读',
  },
  {
    id: 'c4',
    slug: 'tools-and-judgment-ai-era',
    title: '当工具越来越懂我们，如何保持自己的判断',
    category: '科技观察',
    summary: '智能建议正在进入日常决策。便利之外，我们仍然需要理解工具为何给出这样的答案。',
    image: '/assets/images/slide-tech-1794800750.svg',
    meta: '科技观察 · 7 分钟阅读 · 630 次阅读',
  },
];

export const HERO_FEATURED_ARTICLE: ShowcaseArticle = {
  id: 'hero',
  slug: 'slow-reading-in-city',
  title: '把日常过成值得记录的故事：城市里的慢阅读',
  category: '生活方式',
  summary: '在快节奏的信息流里，重新找回专注读完一篇文章的快乐。从街角书店到晨光里的公园长椅，记录那些被文字温暖的片刻。',
  image: '/assets/images/hero-featured-1794800697.svg',
  time: '今天 09:30',
  hot: 99,
  readMinutes: 8,
};

export const SHOWCASE_ARTICLES: ShowcaseArticle[] = [
  {
    id: '1',
    slug: 'seven-micro-changes-in-city',
    title: '城市里正在发生的七个微小变化',
    category: '城市漫游',
    summary: '从街角的共享座椅到重新开放的社区书店，细微之处正在改变我们与城市的相处方式。',
    image: '/assets/images/thumb-travel-1794800697.svg',
    time: '今天 10:12',
    hot: 98,
    readMinutes: 7,
  },
  {
    id: '2',
    slug: 'weekend-slow-reading-list',
    title: '一份适合周末的慢读清单：把时间留给真正想读的内容',
    category: '文化现场',
    summary: '不必追求读完更多。选几篇有意思的文章，留一个不赶时间的下午，就是很好的休息。',
    image: '/assets/images/thumb-culture-1794800697.svg',
    time: '今天 09:45',
    hot: 92,
    readMinutes: 6,
  },
  {
    id: '3',
    slug: 'tools-and-judgment',
    title: '当工具越来越懂我们，如何保持自己的判断',
    category: '科技观察',
    summary: '智能建议正在进入日常决策。便利之外，我们仍然需要理解工具为何给出这样的答案。',
    image: '/assets/images/thumb-tech-1794800697.svg',
    time: '昨天 20:30',
    hot: 89,
    readMinutes: 9,
  },
  {
    id: '4',
    slug: 'weekend-back-to-life',
    title: '把周末还给生活：一次不安排行程的两天',
    category: '生活方式',
    summary: '不打卡、不赶路，只沿着熟悉的街道散步，也许会发现附近一直被忽略的风景。',
    image: '/assets/images/thumb-life-1794800697.svg',
    time: '昨天 18:20',
    hot: 86,
    readMinutes: 5,
  },
  {
    id: '5',
    slug: 'community-bookstore-living-room',
    title: '一间社区书店，如何成为街区的客厅',
    category: '文化现场',
    summary: '书籍只是开始。读书会、展览和邻里交流，让小小的空间承载起更多公共生活。',
    image: '/assets/images/thumb-culture-1794800697.svg',
    time: '11 月 14 日',
    hot: 77,
    readMinutes: 8,
  },
  {
    id: '6',
    slug: 'leave-digital-blank-two-weeks',
    title: '给数字生活留一处空白：减少通知后的两周',
    category: '科技观察',
    summary: '关闭大部分非必要提醒之后，注意力并没有立刻变好，但一些更真实的变化慢慢出现。',
    image: '/assets/images/thumb-tech-1794800697.svg',
    time: '11 月 13 日',
    hot: 74,
    readMinutes: 6,
  },
  {
    id: '7',
    slug: 'depth-reading-three-minutes',
    title: '给注意力一个安静的位置：三分钟开始一次深度阅读',
    category: '生活方式',
    summary: '从放下手机到进入状态，用三个小步骤重新找回专注感，让阅读重新变得轻盈。',
    image: '/assets/images/slide-focus-1794800750.svg',
    time: '11 月 12 日',
    hot: 72,
    readMinutes: 7,
  },
  {
    id: '8',
    slug: 'details-in-familiar-street',
    title: '在熟悉街道发现新细节：一次两小时的无目的散步',
    category: '城市漫游',
    summary: '不设目的地，只跟着光线和声音走，城市会给出一些平时不会留意的答案。',
    image: '/assets/images/slide-city-1794800750.svg',
    time: '11 月 11 日',
    hot: 70,
    readMinutes: 5,
  },
  {
    id: '9',
    slug: 'white-space-in-schedule',
    title: '把留白写进日程：让周末真正休息的四个原则',
    category: '生活方式',
    summary: '少安排一件事，多留出一段时间。休息也可以被认真设计，而不是被填满。',
    image: '/assets/images/slide-weekend-1794800750.svg',
    time: '11 月 10 日',
    hot: 68,
    readMinutes: 8,
  },
  {
    id: '10',
    slug: 'reading-stories-three-readers',
    title: '普通人的生活切片：三位读者的阅读故事',
    category: '文化现场',
    summary: '有人在通勤路上读完了第一本书，有人把读书会开进了社区厨房。记录普通人最真实的阅读时刻。',
    image: '/assets/images/thumb-people-1794800750.svg',
    time: '11 月 9 日',
    hot: 65,
    readMinutes: 6,
  },
  {
    id: '11',
    slug: 'good-looking-and-useful-design',
    title: '好看也好用：日常物品里的设计巧思',
    category: '科技观察',
    summary: '一把顺手的椅子、一盏不刺眼的台灯，好设计往往藏在使用体验的细节里。',
    image: '/assets/images/thumb-design-1794800750.svg',
    time: '11 月 8 日',
    hot: 63,
    readMinutes: 7,
  },
];

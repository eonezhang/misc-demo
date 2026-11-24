import { SHOWCASE_ARTICLES, type ShowcaseArticle } from '../../../pages/home/model/mockData';

export interface Author {
  id: string;
  name: string;
  role: string;
  bio: string;
  avatarChar: string;
  tone: 'coral' | 'amber' | 'blue' | 'green';
  topics: string[];
  articlesCount: number;
  readersCount: string;
  likesCount: string;
}

export interface ColumnData {
  code: string;
  letter: string;
  name: string;
  description: string;
  tone: 'coral' | 'blue' | 'green' | 'amber';
  articleCount: number;
}

export interface TagData {
  label: string;
  count: number;
  description: string;
}

export const AUTHORS: Record<string, Author> = {
  'lin-xi': {
    id: 'lin-xi',
    name: '林溪',
    role: '主任编辑 · 城市观察员',
    bio: '长期关注城市空间更新与社区公共生活，相信散步是理解一座城市最好的方式。曾出版多部城市漫步观察笔记。',
    avatarChar: '林',
    tone: 'amber',
    topics: ['城市漫游', '社区更新', '公共空间'],
    articlesCount: 14,
    readersCount: '12.8k',
    likesCount: '3.6k',
  },
  'chen-mo': {
    id: 'chen-mo',
    name: '陈墨',
    role: '特约撰稿人 · 独立书评人',
    bio: '专注于纸质书出版、独立书店与慢读文化。每年推荐不超过五十本书，只为真正重要的阅读留出时间。',
    avatarChar: '陈',
    tone: 'coral',
    topics: ['文化现场', '独立书店', '慢读清单'],
    articlesCount: 18,
    readersCount: '16.4k',
    likesCount: '4.8k',
  },
  'su-ye': {
    id: 'su-ye',
    name: '苏野',
    role: '科技观察员 · 产品设计师',
    bio: '探索数字工具与人类注意力的边界，撰写关于智能工具、信息极简与深度工作的理性反思。',
    avatarChar: '苏',
    tone: 'blue',
    topics: ['科技观察', '工具哲学', '注意力设计'],
    articlesCount: 12,
    readersCount: '9.2k',
    likesCount: '2.9k',
  },
  'an-lan': {
    id: 'an-lan',
    name: '安澜',
    role: '生活方式主理人 · 摄影师',
    bio: '记录日常里的细微发光时刻。倡导不赶路、不堆砌的留白生活，把寻常周末过得轻盈而丰盛。',
    avatarChar: '安',
    tone: 'green',
    topics: ['生活方式', '周末留白', '日常美学'],
    articlesCount: 16,
    readersCount: '14.1k',
    likesCount: '4.2k',
  },
};

export const COLUMNS: ColumnData[] = [
  {
    code: 'city-walk',
    letter: 'A',
    name: '城市漫游',
    description: '在熟悉的街巷发现新细节，重新测量我们与附近的关系。',
    tone: 'amber',
    articleCount: 12,
  },
  {
    code: 'culture-scene',
    letter: 'B',
    name: '文化现场',
    description: '书店、展览与读书会，记录文化在具体空间里的生长与流动。',
    tone: 'coral',
    articleCount: 18,
  },
  {
    code: 'tech-reflection',
    letter: 'C',
    name: '科技观察',
    description: '关注工具对注意力的重构，在智能浪潮里保持自主思考的节奏。',
    tone: 'blue',
    articleCount: 15,
  },
  {
    code: 'lifestyle',
    letter: 'D',
    name: '生活方式',
    description: '为生活留出空白，探索不被日程填满的日常可能。',
    tone: 'green',
    articleCount: 20,
  },
];

export const TAGS: TagData[] = [
  { label: '慢阅读', count: 9, description: '放下即时反馈，重新找回沉浸在一本书或一篇长文里的专注与平静。' },
  { label: '城市漫步', count: 8, description: '不设目的地，跟随光线、建筑与街道声音，重新发现附近的魅力。' },
  { label: '生活方式', count: 12, description: '认真对待日常里的衣食住行，把时间留给真正带来滋养的人与事。' },
  { label: '注意力管理', count: 7, description: '在通知过载的时代，如何重新掌舵自己的专注力与思考节奏。' },
  { label: '独立书店', count: 6, description: '走进街角的小书店，探索书籍背后的选品巧思与社区温度。' },
  { label: '周末留白', count: 8, description: '少做一点计划，留出一整段不设闹钟的时光，让休息真正发生。' },
  { label: '科技观察', count: 7, description: '保持审慎与好奇，理解工具如何塑造我们的日常决策与感知。' },
  { label: '日常美学', count: 6, description: '一把椅子的弧度、一盏台灯的色温，在物品细节中感受设计巧思。' },
  { label: '社区空间', count: 5, description: '公共座椅、街角花园、社区客厅，探索人与人产生联结的场域。' },
  { label: '数字断舍离', count: 6, description: '减少无意识刷新，在屏幕之外找回真实具体的身体经验。' },
  { label: '人物故事', count: 4, description: '普通人的日常切片，记录那些认真生活、坚持阅读的真实个体。' },
  { label: '深度工作', count: 5, description: '屏蔽杂音，在长时间专注中完成更有价值的思考与创作。' },
];

export function getAuthorById(id: string): Author {
  return AUTHORS[id] || AUTHORS['lin-xi'];
}

export function getAllArticles(): ShowcaseArticle[] {
  return SHOWCASE_ARTICLES;
}

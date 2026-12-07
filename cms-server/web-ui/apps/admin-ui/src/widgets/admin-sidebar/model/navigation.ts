import type { LucideIcon } from 'lucide-react';
import {
  CheckSquare,
  FileClock,
  FileText,
  FolderTree,
  Globe2,
  Image,
  KeyRound,
  LayoutDashboard,
  LayoutTemplate,
  MessageCircle,
  ShieldCheck,
  Sliders,
  Tags,
  Users,
} from 'lucide-react';

export interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  // 仅当路径完全相等时高亮（默认按前缀匹配）
  exact?: boolean;
  requires?: { anyPermission?: string[]; superAdmin?: boolean; allowSuperAdmin?: boolean };
}

export interface NavSection {
  title: string;
  tone: 'default' | 'platform';
  items: NavItem[];
}

export const NAV_SECTIONS: NavSection[] = [
  {
    title: '工作台',
    tone: 'default',
    items: [
      { to: '/dashboard', label: '概览', icon: LayoutDashboard },
    ],
  },
  {
    title: '内容管理',
    tone: 'default',
    items: [
      { to: '/articles', label: '文章管理', icon: FileText, requires: { anyPermission: ['article:create', 'article:readAny'] } },
      { to: '/reviews', label: '文章审核', icon: CheckSquare, requires: { anyPermission: ['article:approve', 'article:reject'] } },
      { to: '/topics', label: '专题管理', icon: LayoutTemplate, requires: { anyPermission: ['topic:create', 'topic:readAny'] } },
      { to: '/topic-reviews', label: '专题审核', icon: CheckSquare, requires: { anyPermission: ['topic:approve', 'topic:reject'] } },
      { to: '/media', label: '媒体库', icon: Image, requires: { anyPermission: ['media:upload', 'media:readAny'] } },
      { to: '/columns', label: '栏目管理', icon: FolderTree, requires: { anyPermission: ['column:manage'] } },
      { to: '/tags', label: '分类与标签', icon: Tags, requires: { anyPermission: ['tag:attach', 'tag:rename'] } },
    ],
  },
  {
    title: '站点设置',
    tone: 'default',
    items: [
      { to: '/homepage-layout', label: '首页版式编排', icon: LayoutTemplate, requires: { anyPermission: ['siteConfig:manage'] } },
      { to: '/site-config', label: '站点参数配置', icon: Sliders, requires: { anyPermission: ['siteConfig:manage'] } },
      { to: '/site-members', label: '本站成员权限', icon: Users, requires: { anyPermission: ['staffAccount:manage'], allowSuperAdmin: true } },
      { to: '/site-roles', label: '站点角色', icon: KeyRound, requires: { anyPermission: ['role:manage'], allowSuperAdmin: true } },
      { to: '/wechat-account', label: '公众号管理', icon: MessageCircle, requires: { anyPermission: ['wechat:read'] } },
    ],
  },
  {
    title: '平台治理',
    tone: 'platform',
    items: [
      { to: '/platform/sites', label: '站点管理', icon: Globe2, requires: { superAdmin: true } },
      { to: '/platform/staff', label: '全局员工账号', icon: ShieldCheck, requires: { superAdmin: true } },
      { to: '/platform/audit-logs', label: '安全审计日志', icon: FileClock, requires: { superAdmin: true } },
    ],
  },
];

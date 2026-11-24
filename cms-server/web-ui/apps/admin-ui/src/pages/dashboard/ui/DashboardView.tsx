import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, CheckCircle2, Clock3, FileText, FolderTree, Image, PenLine, Upload, type LucideIcon } from 'lucide-react';
import { StatusBadge, type AdminArticle } from '../../../entities/article';
import { formatDateTime } from '../../../shared/lib';
import { PageHeader, ui } from '../../../shared/ui';

interface DashboardViewProps {
  username: string | undefined;
  currentSite: string;
  loading: boolean;
  inReviewCount: number;
  draftCount: number;
  approvedCount: number;
  mediaCount: number;
  recentQueue: AdminArticle[];
}

interface StatItem {
  label: string;
  value: number;
  detail: string;
  icon: LucideIcon;
  tone: 'coral' | 'blue' | 'amber' | 'green';
  to: string;
}

const STAT_TONES = {
  coral: 'bg-aux-pink text-aux-pink-ink',
  blue: 'bg-aux-blue text-aux-blue-ink',
  amber: 'bg-aux-apricot text-aux-apricot-ink',
  green: 'bg-aux-mint text-aux-mint-ink',
};

const QUICK_LINKS = [
  { to: '/articles/new', label: '新建文章', icon: PenLine },
  { to: '/media', label: '上传媒体', icon: Upload },
  { to: '/columns', label: '整理栏目', icon: FolderTree },
];

const FLOW_DOTS = ['bg-warning', 'bg-info', 'bg-success'];

const formatToday = () => new Intl.DateTimeFormat('zh-CN', {
  month: 'long',
  day: 'numeric',
  weekday: 'long',
}).format(new Date());

export const DashboardView: React.FC<DashboardViewProps> = ({
  username,
  currentSite,
  loading,
  inReviewCount,
  draftCount,
  approvedCount,
  mediaCount,
  recentQueue,
}) => {
  const stats: StatItem[] = [
    { label: '草稿文章', value: draftCount, detail: '创作中，尚未送审', icon: FileText, tone: 'amber', to: '/articles' },
    { label: '待审核', value: inReviewCount, detail: '等待审核员处理', icon: Clock3, tone: 'blue', to: '/reviews' },
    { label: '已发布', value: approvedCount, detail: '当前线上可读内容', icon: CheckCircle2, tone: 'green', to: '/articles' },
    { label: '媒体素材', value: mediaCount, detail: '图片与音视频文件', icon: Image, tone: 'coral', to: '/media' },
  ];
  const articleTotal = draftCount + inReviewCount + approvedCount;
  const draftStop = articleTotal ? (draftCount / articleTotal) * 100 : 0;
  const reviewStop = articleTotal ? draftStop + (inReviewCount / articleTotal) * 100 : 0;
  const donutBackground = articleTotal
    ? `conic-gradient(var(--color-warning) 0 ${draftStop}%, var(--color-info) ${draftStop}% ${reviewStop}%, var(--color-success) ${reviewStop}% 100%)`
    : 'var(--color-sunken)';

  return (
    <div className="grid gap-[var(--spacing-20)]">
      <div>
        <p className="mb-[var(--spacing-6)] text-xs font-bold text-accent">工作台</p>
        <PageHeader
          title={`早上好，${username || '管理员'}`}
          description={`今天是 ${formatToday()}，这里是「${currentSite}」的最新动态。`}
          actions={
            <>
              <Link to="/articles" className={`${ui.btnSecondary} ${ui.sm}`}>查看内容</Link>
              <Link to="/articles/new" className={`${ui.btnPrimary} ${ui.sm}`}>
                <PenLine className="size-[var(--icon-size-xs)]" strokeWidth={1.8} aria-hidden="true" />
                新建文章
              </Link>
            </>
          }
        />
      </div>

      <section className="grid grid-cols-1 gap-[var(--spacing-16)] sm:grid-cols-2 xl:grid-cols-4" aria-label="站点概览">
        {stats.map(stat => (
          <Link key={stat.label} to={stat.to} className={`${ui.card} p-[var(--spacing-20)] hover:border-border-strong`}>
            <div className="flex items-center justify-between">
              <span className={`grid size-[var(--spacing-40)] place-items-center rounded-md ${STAT_TONES[stat.tone]}`}>
                <stat.icon className="size-[var(--icon-size-md)]" strokeWidth={1.8} aria-hidden="true" />
              </span>
              <ArrowRight className="size-[var(--icon-size-xs)] text-ink-tertiary" strokeWidth={1.8} aria-hidden="true" />
            </div>
            <p className="mt-[var(--spacing-14)] text-sm text-ink-tertiary">{stat.label}</p>
            <p className="mt-[var(--spacing-4)] text-[calc(var(--spacing)*30)] font-semibold leading-none tracking-tight text-ink tabular-nums">{loading ? '—' : stat.value}</p>
            <p className="mt-[var(--spacing-8)] text-xs text-ink-tertiary">{stat.detail}</p>
          </Link>
        ))}
      </section>

      <section className="grid grid-cols-1 gap-[var(--spacing-20)] xl:grid-cols-[1.6fr_1fr]">
        <div className={`${ui.card} p-[var(--spacing-24)]`}>
          <div className="flex items-start justify-between gap-[var(--spacing-16)]">
            <div>
              <h2 className="text-lg font-semibold text-ink">稿件流转</h2>
              <p className="mt-[var(--spacing-2)] text-xs text-ink-tertiary">当前站点的内容生命周期</p>
            </div>
            <span className="text-xs text-ink-tertiary">共 {loading ? '—' : articleTotal} 篇</span>
          </div>
          <ol className="relative mt-[var(--spacing-32)] grid grid-cols-3 gap-[var(--spacing-16)]">
            <span className="absolute left-[var(--spacing-8)] right-[var(--spacing-8)] top-[7px] h-px bg-border-strong" aria-hidden="true" />
            {stats.slice(0, 3).map((stat, index) => (
              <li key={stat.label} className="relative">
                <span className={`relative z-inset block size-[var(--spacing-14)] rounded-circle ${FLOW_DOTS[index]} ring-4 ring-surface`} aria-hidden="true" />
                <Link to={stat.to} className="mt-[var(--spacing-16)] block">
                  <strong className="text-2xl text-ink tabular-nums">{loading ? '—' : stat.value}</strong>
                  <span className="mt-[var(--spacing-6)] block text-sm text-ink-secondary">{stat.label}</span>
                  <span className="mt-[var(--spacing-2)] block text-xs text-ink-tertiary">{stat.detail}</span>
                </Link>
              </li>
            ))}
          </ol>
        </div>

        <div className={`${ui.card} p-[var(--spacing-24)]`}>
          <div>
            <h2 className="text-lg font-semibold text-ink">内容分类</h2>
            <p className="mt-[var(--spacing-2)] text-xs text-ink-tertiary">按稿件状态分布</p>
          </div>
          <div className="mt-[var(--spacing-24)] flex items-center gap-[var(--spacing-24)]">
            <div className="relative size-[150px] shrink-0 rounded-circle" style={{ background: donutBackground }} role="img" aria-label="稿件状态分布环形图">
              <div className="absolute inset-[26px] grid place-content-center rounded-circle bg-surface text-center">
                <strong className="text-2xl text-ink tabular-nums">{loading ? '—' : articleTotal}</strong>
                <small className="text-2xs text-ink-tertiary">篇文章</small>
              </div>
            </div>
            <ul className="grid flex-1 gap-[var(--spacing-10)] text-sm">
              <li className="flex items-center gap-[var(--spacing-8)]"><span className="size-[var(--spacing-10)] rounded-sm bg-warning" /><span className="text-ink-secondary">草稿</span><strong className="ml-auto tabular-nums">{draftCount}</strong></li>
              <li className="flex items-center gap-[var(--spacing-8)]"><span className="size-[var(--spacing-10)] rounded-sm bg-info" /><span className="text-ink-secondary">待审核</span><strong className="ml-auto tabular-nums">{inReviewCount}</strong></li>
              <li className="flex items-center gap-[var(--spacing-8)]"><span className="size-[var(--spacing-10)] rounded-sm bg-success" /><span className="text-ink-secondary">已发布</span><strong className="ml-auto tabular-nums">{approvedCount}</strong></li>
            </ul>
          </div>
        </div>
      </section>

      <section className="grid grid-cols-1 gap-[var(--spacing-20)] xl:grid-cols-[1.6fr_1fr] xl:items-start">
        <div className={`${ui.card} overflow-hidden`}>
          <div className={ui.cardHeader}>
            <div>
              <h2 className={ui.cardTitle}>最近文章</h2>
              <p className="mt-[var(--spacing-2)] text-xs text-ink-tertiary">最新提交审核的内容</p>
            </div>
            <Link to="/articles" className="text-sm font-semibold text-ink-secondary hover:text-accent">全部 →</Link>
          </div>
          {loading ? (
            <div className={ui.empty}>正在加载文章</div>
          ) : recentQueue.length === 0 ? (
            <div className={ui.empty}>暂无待审核文章</div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead><tr><th className={ui.th}>标题</th><th className={ui.th}>状态</th><th className={ui.th}>作者</th><th className={ui.th}>更新时间</th></tr></thead>
                <tbody>
                  {recentQueue.slice(0, 5).map(item => (
                    <tr key={item.id} className={ui.tr}>
                      <td className={`${ui.td} max-w-xs`}><Link to={`/articles/${item.id}/edit`} className="font-semibold text-ink hover:text-accent">{item.title}</Link></td>
                      <td className={ui.td}><StatusBadge publicationState={item.publicationState} reviewState={item.reviewState} /></td>
                      <td className={ui.td}>{item.authorUsername}</td>
                      <td className={`${ui.td} whitespace-nowrap tabular-nums`}>{formatDateTime(item.updatedAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className={`${ui.card} p-[var(--spacing-24)]`}>
          <div>
            <h2 className={ui.cardTitle}>最新动态</h2>
            <p className="mt-[var(--spacing-2)] text-xs text-ink-tertiary">站点活动与快捷入口</p>
          </div>
          <ul className="mt-[var(--spacing-20)] grid gap-[var(--spacing-16)]">
            <li className="relative grid grid-cols-[30px_minmax(0,1fr)] gap-[var(--spacing-12)]">
              <span className="grid size-[var(--spacing-32)] place-items-center rounded-circle bg-sunken text-sm" aria-hidden="true"><Clock3 className="size-[var(--icon-size-xs)]" /></span>
              <div className="text-sm text-ink-secondary"><strong className="text-ink">{inReviewCount} 篇内容</strong>等待审核<span className="mt-[var(--spacing-2)] block text-xs text-ink-tertiary">实时</span></div>
            </li>
            <li className="relative grid grid-cols-[30px_minmax(0,1fr)] gap-[var(--spacing-12)]">
              <span className="grid size-[var(--spacing-32)] place-items-center rounded-circle bg-sunken text-sm" aria-hidden="true"><Image className="size-[var(--icon-size-xs)]" /></span>
              <div className="text-sm text-ink-secondary"><strong className="text-ink">{mediaCount} 个素材</strong>可用于文章<span className="mt-[var(--spacing-2)] block text-xs text-ink-tertiary">媒体库</span></div>
            </li>
          </ul>
          <div className="mt-[var(--spacing-20)] border-t border-border-subtle pt-[var(--spacing-12)]">
            {QUICK_LINKS.map(({ to, label, icon: Icon }) => (
              <Link key={to} to={to} className="flex min-h-[var(--button-height-md)] items-center gap-[var(--spacing-10)] rounded-md px-[var(--spacing-8)] text-sm text-ink-secondary hover:bg-surface-hover hover:text-ink">
                <Icon className="size-[var(--icon-size-xs)] text-ink-tertiary" strokeWidth={1.8} aria-hidden="true" />
                <span className="flex-1">{label}</span>
                <ArrowRight className="size-[var(--icon-size-xs)]" strokeWidth={1.8} aria-hidden="true" />
              </Link>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
};

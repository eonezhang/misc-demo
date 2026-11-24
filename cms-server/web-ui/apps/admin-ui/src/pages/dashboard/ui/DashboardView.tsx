import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, ExternalLink, FolderTree, ImageUp, PenLine } from 'lucide-react';
import { StatusBadge, StatusDot, type AdminArticle } from '../../../entities/article';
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

type StageTone = 'draft' | 'review' | 'live';

interface Stage {
  tone: StageTone;
  label: string;
  hint: string;
  count: number;
  to: string;
}

const QUICK_LINKS = [
  { to: '/articles/new', label: '写一篇草稿', icon: PenLine },
  { to: '/media', label: '上传素材', icon: ImageUp },
  { to: '/columns', label: '调整栏目树', icon: FolderTree },
];

const Figure: React.FC<{ loading: boolean; value: number }> = ({ loading, value }) => (
  <span className="font-serif text-[32px] leading-none font-medium text-fg tabular-nums">{loading ? '—' : value}</span>
);

export const DashboardView: React.FC<DashboardViewProps> = ({
  currentSite,
  loading,
  inReviewCount,
  draftCount,
  approvedCount,
  mediaCount,
  recentQueue,
}) => {
  const stages: Stage[] = [
    { tone: 'draft', label: '草稿', hint: '创作中，尚未送审', count: draftCount, to: '/articles' },
    { tone: 'review', label: '待审核', hint: '等待审核员裁决', count: inReviewCount, to: '/reviews' },
    { tone: 'live', label: '已通过 / 上线', hint: '读者在前台可见', count: approvedCount, to: '/articles' },
  ];

  return (
    <div className="space-y-[var(--spacing-24)]">
      <PageHeader
        title="工作概览"
        description={
          <>
            站点 <span className="font-mono text-fg">{currentSite}</span> 的稿件、素材与审校进度
          </>
        }
        actions={
          <>
            <a
              href={`http://localhost:5173/?site=${encodeURIComponent(currentSite)}`}
              target="_blank"
              rel="noreferrer"
              className={ui.btnSecondary}
            >
              <span>前台预览</span>
              <ExternalLink className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
            </a>
            <Link to="/articles/new" className={ui.btnPrimary}>
              <PenLine className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>写新文章</span>
            </Link>
          </>
        }
      />

      {/* 稿件流转：草稿 → 待审核 → 上线，加一格素材总数 */}
      <section className="grid grid-cols-1 lg:grid-cols-4 gap-[var(--spacing-16)]">
        <div className={`${ui.card} lg:col-span-3 px-[var(--spacing-24)] pt-[var(--spacing-20)] pb-[var(--spacing-24)]`}>
          <div className="flex items-center justify-between">
            <h2 className={ui.cardTitle}>稿件流转</h2>
            <span className={ui.hint}>按当前状态统计</span>
          </div>

          <ol className="relative mt-[var(--spacing-24)] grid grid-cols-3">
            {/* 流转线：贯穿三个阶段的色点 */}
            <span aria-hidden className="absolute left-0 right-0 top-[3px] h-px bg-line-strong" />
            {stages.map(stage => (
              <li key={stage.label} className="relative pr-[var(--spacing-24)]">
                <div className="relative flex h-[7px] items-center">
                  <StatusDot tone={stage.tone} className="ring-4 ring-surface" />
                </div>
                <Link to={stage.to} className="group mt-[var(--spacing-16)] block">
                  <div className="flex items-baseline gap-[var(--spacing-8)]">
                    <Figure loading={loading} value={stage.count} />
                    <ArrowRight
                      className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3 opacity-0 -translate-x-[var(--spacing-4)] transition-[opacity,transform] duration-150 group-hover:opacity-100 group-hover:translate-x-0"
                      strokeWidth={1.5}
                    />
                  </div>
                  <div className="mt-[var(--spacing-8)] text-sm text-fg">{stage.label}</div>
                  <div className="mt-[var(--spacing-2)] text-meta text-fg-3">{stage.hint}</div>
                </Link>
              </li>
            ))}
          </ol>
        </div>

        <Link
          to="/media"
          className={`${ui.card} group px-[var(--spacing-24)] pt-[var(--spacing-20)] pb-[var(--spacing-24)] flex flex-col transition-colors hover:bg-raised/60`}
        >
          <h2 className="text-sm text-fg-2">媒体素材</h2>
          <div className="mt-auto pt-[var(--spacing-24)]">
            <Figure loading={loading} value={mediaCount} />
            <div className="mt-[var(--spacing-8)] text-meta text-fg-3">图片与音视频托管文件</div>
          </div>
        </Link>
      </section>

      <section className="grid grid-cols-1 lg:grid-cols-3 gap-[var(--spacing-16)] items-start">
        {/* 最近待审 */}
        <div className={`${ui.card} lg:col-span-2`}>
          <div className={ui.cardHeader}>
            <div>
              <h2 className={ui.cardTitle}>最近待审</h2>
              <p className={`${ui.hint} mt-[var(--spacing-2)]`}>按提审时间倒序</p>
            </div>
            <Link to="/reviews" className={`${ui.btnGhost} ${ui.sm}`}>
              <span>进入审校台</span>
              <ArrowRight className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
            </Link>
          </div>

          {loading ? (
            <div className={ui.empty}>正在加载审校任务</div>
          ) : recentQueue.length === 0 ? (
            <div className={ui.empty}>没有待审核的稿件</div>
          ) : (
            <ul>
              {recentQueue.map(item => (
                <li key={item.id} className="px-[var(--spacing-20)] py-[var(--spacing-16)] flex items-center gap-[var(--spacing-16)] border-b border-line last:border-b-0">
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-[var(--spacing-8)]">
                      <span className="text-sm font-medium text-fg truncate">{item.title}</span>
                      <StatusBadge publicationState={item.publicationState} reviewState={item.reviewState} />
                    </div>
                    <div className="mt-[var(--spacing-4)] flex flex-wrap items-center gap-x-[var(--spacing-12)] gap-y-[var(--spacing-4)] text-meta text-fg-3">
                      <span>{item.authorUsername}</span>
                      <span>栏目 {item.columnName || item.columnId || '未分配'}</span>
                      <span className="tabular-nums">{formatDateTime(item.updatedAt)}</span>
                    </div>
                  </div>
                  <Link to="/reviews" className={`${ui.btnSecondary} ${ui.sm} shrink-0`}>
                    审校
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="space-y-[var(--spacing-16)]">
          <div className={ui.card}>
            <h2 className={`${ui.cardTitle} px-[var(--spacing-20)] pt-[var(--spacing-16)] pb-[var(--spacing-8)]`}>常用操作</h2>
            <ul className="px-[var(--spacing-8)] pb-[var(--spacing-8)]">
              {QUICK_LINKS.map(({ to, label, icon: Icon }) => (
                <li key={to}>
                  <Link
                    to={to}
                    className="group flex items-center gap-[var(--spacing-10)] h-[var(--spacing-40)] px-[var(--spacing-12)] rounded-lg text-sm text-fg-2 hover:bg-raised hover:text-fg transition-colors"
                  >
                    <Icon className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
                    <span className="flex-1">{label}</span>
                    <ArrowRight
                      className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3 opacity-0 group-hover:opacity-100 transition-opacity"
                      strokeWidth={1.5}
                    />
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          <div className="rounded-xl border border-line px-[var(--spacing-20)] py-[var(--spacing-16)]">
            <h2 className="text-sm font-medium text-fg">审校规则</h2>
            <dl className="mt-[var(--spacing-12)] space-y-[var(--spacing-12)] text-meta">
              <div>
                <dt className="text-fg">不能审核自己的稿件</dt>
                <dd className="text-fg-3">作者提交的文章须由其他审核员处理</dd>
              </div>
              <div>
                <dt className="text-fg">审核通过即发布</dt>
                <dd className="text-fg-3">通过后立即上线，或按预约时间上线</dd>
              </div>
              <div>
                <dt className="text-fg">版本号防覆盖</dt>
                <dd className="text-fg-3">编辑与审核都会校验版本号，避免并发修改互相覆盖</dd>
              </div>
            </dl>
          </div>
        </div>
      </section>
    </div>
  );
};

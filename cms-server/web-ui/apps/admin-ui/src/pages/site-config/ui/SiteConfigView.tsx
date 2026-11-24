import React from 'react';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import type { SiteConfigChange, SiteConfigMap } from '../model/types';
import { ArrowRight, History, X } from 'lucide-react';

interface SiteConfigViewProps {
  configs: SiteConfigMap;
  formValues: Record<string, string>;
  loading: boolean;
  canManage: boolean;
  savingKey: string | null;
  historyOpen: boolean;
  changes: SiteConfigChange[];
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onFieldChange: (key: string, value: string) => void;
  onSaveKey: (key: string) => void;
  onOpenHistory: () => void;
  onCloseHistory: () => void;
}

export const SiteConfigView: React.FC<SiteConfigViewProps> = ({
  configs,
  formValues,
  loading,
  canManage,
  savingKey,
  historyOpen,
  changes,
  toasts,
  onDismissToast,
  onFieldChange,
  onSaveKey,
  onOpenHistory,
  onCloseHistory,
}) => {
  const renderConfigRow = (
    key: string,
    label: string,
    desc: string,
    placeholder = '',
    type = 'text'
  ) => {
    const item = configs[key];
    const val = formValues[key] ?? '';
    const isDirty = item?.value != null ? String(item.value) !== val : val !== '';
    const inputId = `config-${key}`;

    return (
      <div className="px-[var(--spacing-20)] py-[var(--spacing-16)] border-b border-line last:border-b-0 grid grid-cols-1 sm:grid-cols-[minmax(0,1fr)_minmax(0,26rem)] sm:items-center gap-[var(--spacing-12)] sm:gap-[var(--spacing-24)]">
        <div className="min-w-0">
          <div className="flex items-baseline gap-[var(--spacing-8)] flex-wrap">
            <label htmlFor={inputId} className="text-sm font-medium text-fg">{label}</label>
            <span className="font-mono text-xs text-fg-3">{key}</span>
          </div>
          <p className="mt-[var(--spacing-2)] text-meta text-fg-3">{desc}</p>
        </div>

        <div className="flex items-center gap-[var(--spacing-8)]">
          <input
            id={inputId}
            type={type}
            disabled={!canManage}
            placeholder={placeholder}
            value={val}
            onChange={e => onFieldChange(key, e.target.value)}
            className={`${ui.input} ${type === 'number' ? 'tabular-nums' : ''}`}
          />
          {canManage && (
            <button
              type="button"
              disabled={!isDirty || savingKey === key}
              onClick={() => onSaveKey(key)}
              className={`${ui.btnPrimary} shrink-0`}
            >
              {savingKey === key ? '保存中' : '保存'}
            </button>
          )}
        </div>
      </div>
    );
  };

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="站点配置"
        description="维护当前站点的 12 个关键配置项，改动即时生效，并留下只增不改的变更记录"
        actions={
          <button type="button" onClick={onOpenHistory} className={ui.btnSecondary}>
            <History className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
            <span>变更记录</span>
          </button>
        }
      />

      {loading ? (
        <div className={ui.empty}>正在加载站点配置</div>
      ) : (
        <div className="space-y-[var(--spacing-24)]">
          {/* 1. 品牌与公共信息 */}
          <section className={ui.card}>
            <div className={ui.cardHeader}>
              <h2 className={ui.cardTitle}>品牌与公共展示</h2>
            </div>
            {renderConfigRow('siteName', '站点全称（必填）', '展示在前台页头、SEO 兜底标题及页脚版权中')}
            {renderConfigRow('tagline', '站点标语', '前台导航条顶栏公告与导语')}
            {renderConfigRow('footerText', '页脚版权文案', '展示在前台页面底部的版权信息')}
            {renderConfigRow('icpNumber', 'ICP 备案号', '前台底部的官方备案编号')}
            {renderConfigRow('contactEmail', '联系邮箱', '前台底部“联系我们”展示的邮箱')}
            {renderConfigRow('logoMediaId', '站点 Logo 媒体 ID', '引用媒体库中的图片 ID 作为站点主 Logo')}
          </section>

          {/* 2. 内容规范与治理 */}
          <section className={ui.card}>
            <div className={ui.cardHeader}>
              <h2 className={ui.cardTitle}>内容创作规范</h2>
            </div>
            {renderConfigRow('maxTagsPerArticle', '每篇文章标签上限', '取值 5–10，超出上限时提审会被拦截', '10', 'number')}
            {renderConfigRow('summaryMaxLength', '摘要长度上限（字）', '限制文章摘要的字数，默认 500', '500', 'number')}
            {renderConfigRow('defaultKeywords', '站点默认关键词', '文章未填写 SEO 关键词时的兜底词，逗号分隔')}
          </section>

          {/* 3. 网络与环境参数 */}
          <section className={ui.card}>
            <div className={ui.cardHeader}>
              <h2 className={ui.cardTitle}>环境地址与时区</h2>
            </div>
            {renderConfigRow('timezone', '站点默认时区', '影响后台预约发布时间录入与前台日期展示，默认 Asia/Shanghai')}
            {renderConfigRow('mediaAccessPrefix', '媒体访问公网前缀', '须以 https:// 开头、结尾不带斜杠，如 https://localhost:8081/uploads')}
            {renderConfigRow('sitePublicBaseUrl', '前台网站根地址', '用于生成 SEO canonical 与分享链接，须以 https:// 开头、结尾不带斜杠')}
          </section>
        </div>
      )}

      {/* 变更记录抽屉 */}
      {historyOpen && (
        <div className="fixed inset-0 z-50 flex justify-end bg-fg/30">
          <div
            className="w-full max-w-xl h-full flex flex-col bg-surface border-l border-line shadow-[0_8px_24px_rgba(0,0,0,0.08)]"
            role="dialog"
            aria-modal="true"
            aria-labelledby="config-history-title"
          >
            <div className={ui.cardHeader}>
              <div>
                <h3 id="config-history-title" className={ui.cardTitle}>配置变更记录</h3>
                <p className={`${ui.hint} mt-[var(--spacing-2)]`}>只增不改</p>
              </div>
              <button
                type="button"
                onClick={onCloseHistory}
                className={`${ui.btnGhost} ${ui.icon}`}
                aria-label="关闭"
              >
                <X className="w-[18px] h-[18px]" strokeWidth={1.5} />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto">
              {changes.length === 0 ? (
                <div className={ui.empty}>暂无配置变更记录</div>
              ) : (
                <ul>
                  {changes.map((c, i) => (
                    <li key={i} className="px-[var(--spacing-20)] py-[var(--spacing-16)] border-b border-line last:border-b-0">
                      <div className="flex items-center justify-between gap-[var(--spacing-16)]">
                        <span className="font-mono text-sm text-fg">{c.key}</span>
                        <span className="text-meta text-fg-3 tabular-nums shrink-0">{formatDateTime(c.changedAt)}</span>
                      </div>
                      <div className="mt-[var(--spacing-4)] text-meta text-fg-3">操作人 {c.changedBy}</div>
                      <div className="mt-[var(--spacing-8)] flex items-center gap-[var(--spacing-8)] text-meta min-w-0">
                        <span className="font-mono text-fg-3 line-through truncate" title={c.oldValue ?? undefined}>
                          {c.oldValue ?? '（空）'}
                        </span>
                        <ArrowRight className="w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 text-fg-3" strokeWidth={1.5} />
                        <span className="font-mono text-fg truncate" title={c.newValue}>{c.newValue}</span>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

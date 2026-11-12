import React from 'react';
import { ToastContainer, type ToastMessage } from '../../../shared/ui';
import type { SiteConfigChange, SiteConfigMap } from '../model/types';
import { History, X } from 'lucide-react';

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

    return (
      <div className="p-4 bg-white rounded-xl border border-[#e2ebd9] flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs">
        <div className="max-w-md">
          <label className="font-semibold text-ink block">{label}</label>
          <span className="text-[10px] font-mono text-[#8ca08f] block">{key}</span>
          <p className="text-[11px] text-[#718573] mt-0.5">{desc}</p>
        </div>

        <div className="flex items-center gap-2 flex-1 sm:max-w-sm justify-end">
          <input
            type={type}
            disabled={!canManage}
            placeholder={placeholder}
            value={val}
            onChange={e => onFieldChange(key, e.target.value)}
            className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none text-ink bg-[#fbfdfa] focus:border-forest"
          />
          {canManage && (
            <button
              type="button"
              disabled={!isDirty || savingKey === key}
              onClick={() => onSaveKey(key)}
              className="px-3.5 py-2 rounded-xl bg-forest hover:bg-forest-dark text-white font-semibold shadow disabled:opacity-30 shrink-0 transition-colors"
            >
              {savingKey === key ? '...' : '保存'}
            </button>
          )}
        </div>
      </div>
    );
  };

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      {/* 头部 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Site Configuration / 站点参数
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            站点配置与留痕
          </h1>
          <p className="text-xs text-[#718573] mt-1">
            维护当前站点的 12 个关键配置项。所有改动即时生效，并产生只增不改的审计记录。
          </p>
        </div>

        <button
          type="button"
          onClick={onOpenHistory}
          className="inline-flex items-center gap-1.5 bg-white border border-[#d6e0d3] hover:bg-forest-soft text-[#536b56] px-4 py-2.5 rounded-xl text-xs font-semibold shadow-sm transition-colors"
        >
          <History className="w-4 h-4 text-forest" />
          <span>查看变更留痕历史</span>
        </button>
      </div>

      {loading ? (
        <div className="py-20 text-center text-xs text-[#718573]">正在加载站点配置...</div>
      ) : (
        <div className="space-y-6">
          {/* 1. 品牌与公共信息 */}
          <section className="space-y-3">
            <h3 className="font-serif font-bold text-base text-ink flex items-center gap-2">
              <span className="w-2 h-2 rounded-full bg-forest" />
              <span>品牌与公共展示 (Brand & Public)</span>
            </h3>
            <div className="space-y-2">
              {renderConfigRow('siteName', '站点全称 (必填)', '展示在前台页头、SEO 兜底标题及页脚版权中')}
              {renderConfigRow('tagline', '站点标语 (Tagline)', '前台导航条顶栏公告与导语')}
              {renderConfigRow('footerText', '页脚版权文案', '展示在前台页面底部的版权信息')}
              {renderConfigRow('icpNumber', 'ICP 备案号', '前台底部的官方备案编号')}
              {renderConfigRow('contactEmail', '联系合作邮箱', '前台底部联系我们展示的邮箱')}
              {renderConfigRow('logoMediaId', '站点 Logo 媒体 ID', '引用媒体库中的图片 ID 作为站点主 Logo')}
            </div>
          </section>

          {/* 2. 内容规范与治理 */}
          <section className="space-y-3">
            <h3 className="font-serif font-bold text-base text-ink flex items-center gap-2">
              <span className="w-2 h-2 rounded-full bg-terracotta" />
              <span>内容创作规范 (Content Governance)</span>
            </h3>
            <div className="space-y-2">
              {renderConfigRow('maxTagsPerArticle', '每篇文章标签上限', '合法区间 5 到 10 之间，超出上限时提审将报错拦截', '10', 'number')}
              {renderConfigRow('summaryMaxLength', '摘要最大长度限制 (字数)', '限制自述摘要的字符数，默认 500 字', '500', 'number')}
              {renderConfigRow('defaultKeywords', '站点全局默认关键词', '当文章未填写 SEO 关键词时的通用兜底词库 (逗号分隔)')}
            </div>
          </section>

          {/* 3. 网络与环境参数 */}
          <section className="space-y-3">
            <h3 className="font-serif font-bold text-base text-ink flex items-center gap-2">
              <span className="w-2 h-2 rounded-full bg-[#2b5aa0]" />
              <span>环境地址与时区 (Network & Timezone)</span>
            </h3>
            <div className="space-y-2">
              {renderConfigRow('timezone', '站点默认时区', '影响后台预约发布时间录入与前台日期展示，默认 Asia/Shanghai')}
              {renderConfigRow('mediaAccessPrefix', '媒体访问公网前缀', '必须以 https:// 开头且结尾无斜杠，如 https://localhost:8081/uploads')}
              {renderConfigRow('sitePublicBaseUrl', '前台网站根地址', '生成 SEO canonical 与社交分享链接的根域名，必须以 https:// 开头且结尾无斜杠')}
            </div>
          </section>
        </div>
      )}

      {/* 变更留痕抽屉 */}
      {historyOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-end bg-black/50 backdrop-blur-sm">
          <div className="bg-white w-full max-w-xl h-full shadow-2xl flex flex-col border-l border-[#dce5d8] overflow-hidden">
            <div className="p-5 border-b border-[#e5ebe0] flex items-center justify-between bg-[#f8faf6]">
              <div className="flex items-center gap-2">
                <History className="w-5 h-5 text-forest" />
                <h3 className="font-bold text-base text-ink font-serif">配置变更留痕 (只增不改)</h3>
              </div>
              <button
                type="button"
                onClick={onCloseHistory}
                className="p-1 rounded-lg hover:bg-forest-soft text-[#718573]"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto p-6 space-y-3 text-xs">
              {changes.length === 0 ? (
                <div className="py-20 text-center text-[#788e7b]">本站暂无配置变更留痕记录。</div>
              ) : (
                changes.map((c, i) => (
                  <div key={i} className="p-3.5 rounded-xl border border-[#e2e9df] bg-[#f9faf7] space-y-1.5">
                    <div className="flex items-center justify-between">
                      <span className="font-bold text-forest font-mono">{c.key}</span>
                      <span className="text-[10px] text-[#8ea090]">
                        {new Date(c.changedAt).toLocaleString()}
                      </span>
                    </div>
                    <div className="text-[11px] text-[#556957]">
                      操作人: <span className="font-semibold">{c.changedBy}</span>
                    </div>
                    <div className="text-[11px] grid grid-cols-2 gap-2 pt-1 border-t border-[#edf2ea]">
                      <div className="truncate text-red-700">旧值: {c.oldValue ?? '(空)'}</div>
                      <div className="truncate text-forest font-semibold">新值: {c.newValue}</div>
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

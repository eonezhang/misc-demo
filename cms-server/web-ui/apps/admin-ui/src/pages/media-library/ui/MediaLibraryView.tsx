import React, { useState } from 'react';
import type { MediaItem } from '@/entities/media';
import type { PageResponse } from '@/shared/api';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import {
  Upload,
  Search,
  LayoutGrid,
  List,
  Video,
  Music,
  Trash2,
  Copy,
  ExternalLink,
  ArrowLeft,
  ArrowRight,
  Files,
  Images,
  Film,
} from 'lucide-react';

interface MediaLibraryViewProps {
  data: PageResponse<MediaItem>;
  loading: boolean;
  canUpload: boolean;
  canDelete: boolean;
  uploading: boolean;
  type: string;
  searchQuery: string;
  page: number;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onTypeChange: (type: string) => void;
  onSearchQueryChange: (query: string) => void;
  onPageChange: (page: number) => void;
  // 返回 false 表示未通过前端初筛，此时保留文件选择框的值
  onUpload: (file: File) => Promise<boolean>;
  onDelete: (item: MediaItem) => void;
  onCopySnippet: (item: MediaItem) => void;
}

const TYPE_LABEL: Record<string, string> = {
  IMAGE: '图片',
  VIDEO: '视频',
  AUDIO: '音频',
};

const typeLabel = (type: string) => TYPE_LABEL[type] ?? type;
const sizeLabel = (size: number) => `${(size / 1024).toFixed(0)} KB`;
const hasPreview = (item: MediaItem) => Boolean(item.thumbnailUrl || (item.type === 'IMAGE' && item.url));

const viewToggle = (active: boolean) =>
  `inline-flex items-center justify-center w-[var(--spacing-32)] h-[var(--spacing-28)] rounded-md transition-colors duration-150 ${
    active ? 'bg-forest-soft text-forest-deep' : 'text-fg-3 hover:text-fg'
  }`;

export const MediaLibraryView: React.FC<MediaLibraryViewProps> = ({
  data,
  loading,
  canUpload,
  canDelete,
  uploading,
  type,
  searchQuery,
  page,
  toasts,
  onDismissToast,
  onTypeChange,
  onSearchQueryChange,
  onPageChange,
  onUpload,
  onDelete,
  onCopySnippet,
}) => {
  const [viewMode, setViewMode] = useState<'card' | 'list'>('card');
  const imageCount = data.items.filter(item => item.type === 'IMAGE').length;
  const audioVideoCount = data.items.length - imageCount;

  const handleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const input = e.target;
    const file = input.files?.[0];
    if (!file) return;
    if (await onUpload(file)) input.value = '';
  };

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <div>
        <p className="mb-[var(--spacing-6)] text-xs font-bold text-accent">内容管理</p>
        <PageHeader
        title="媒体库"
        description={
          <>
            上传后由服务端生成缩略图并直接分发，正文统一以 <span className="font-mono text-fg">media://</span> 占位引用
          </>
        }
        actions={
          canUpload && (
            <label className={`${ui.btnPrimary} ${uploading ? 'opacity-50 pointer-events-none' : ''}`}>
              <Upload className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>{uploading ? '正在上传' : '上传新素材'}</span>
              <input
                type="file"
                onChange={handleUpload}
                accept=".jpg,.jpeg,.png,.gif,.mp3,.wav,.mp4,.webp"
                className="sr-only"
                disabled={uploading}
              />
            </label>
          )
          }
        />
      </div>

      <section className="grid grid-cols-1 gap-[var(--spacing-14)] sm:grid-cols-3" aria-label="媒体库概览">
        {[
          { label: '全部素材', value: data.total, icon: Files, tone: 'bg-aux-pink text-aux-pink-ink' },
          { label: '当前页图片', value: imageCount, icon: Images, tone: 'bg-aux-blue text-aux-blue-ink' },
          { label: '当前页音视频', value: audioVideoCount, icon: Film, tone: 'bg-aux-apricot text-aux-apricot-ink' },
        ].map(stat => (
          <div key={stat.label} className={`${ui.card} flex items-center gap-[var(--spacing-12)] p-[var(--spacing-16)]`}>
            <span className={`grid size-[var(--spacing-40)] shrink-0 place-items-center rounded-md ${stat.tone}`}>
              <stat.icon className="size-[var(--icon-size-md)]" strokeWidth={1.8} aria-hidden="true" />
            </span>
            <span>
              <strong className="block text-xl text-ink tabular-nums">{stat.value}</strong>
              <small className="text-xs text-ink-tertiary">{stat.label}</small>
            </span>
          </div>
        ))}
      </section>

      {/* 筛选与检索工具栏 */}
      <div className={`${ui.card} flex flex-col gap-[var(--spacing-16)] p-[var(--spacing-16)] sm:flex-row sm:items-center sm:justify-between`}>
        <div className="flex items-center gap-[var(--spacing-8)] flex-1">
          <div className="relative flex-1 max-w-sm">
            <Search
              className="absolute left-[var(--spacing-12)] top-[var(--spacing-4)]/2 -translate-y-[var(--spacing-4)]/2 w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3 pointer-events-none"
              strokeWidth={1.5}
            />
            <input
              type="search"
              placeholder="搜索文件名"
              aria-label="搜索文件名"
              value={searchQuery}
              onChange={e => onSearchQueryChange(e.target.value)}
              className={`${ui.input} pl-[calc(var(--spacing)*36)]`}
            />
          </div>

          <select
            value={type}
            onChange={e => onTypeChange(e.target.value)}
            aria-label="媒体类型"
            className={`${ui.input} w-auto! cursor-pointer`}
          >
            <option value="">全部类型</option>
            <option value="IMAGE">图片（jpg、png、gif）</option>
            <option value="VIDEO">视频（mp4）</option>
            <option value="AUDIO">音频（mp3、wav）</option>
          </select>
        </div>

        {/* 视图模式切换 */}
        <div className="inline-flex items-center gap-[var(--spacing-4)] self-start sm:self-auto rounded-lg border border-line-strong bg-surface p-[var(--spacing-2)]">
          <button
            type="button"
            onClick={() => setViewMode('card')}
            aria-label="卡片视图"
            aria-pressed={viewMode === 'card'}
            className={viewToggle(viewMode === 'card')}
          >
            <LayoutGrid className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
          </button>
          <button
            type="button"
            onClick={() => setViewMode('list')}
            aria-label="列表视图"
            aria-pressed={viewMode === 'list'}
            className={viewToggle(viewMode === 'list')}
          >
            <List className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
          </button>
        </div>
      </div>

      {/* 媒体展示 */}
      {loading ? (
        <div className={ui.empty}>正在加载素材库</div>
      ) : data.items.length === 0 ? (
        <div className={`${ui.card} ${ui.empty}`}>暂无匹配的媒体文件，可在右上角上传素材</div>
      ) : viewMode === 'card' ? (
        <div className="grid grid-cols-2 gap-[var(--spacing-14)] md:grid-cols-3 xl:grid-cols-4">
          {data.items.map(item => (
            <div
              key={item.id}
              className={`${ui.card} p-[var(--spacing-8)] flex flex-col transition-colors duration-150 hover:border-line-strong`}
            >
              <div className="relative flex aspect-[4/3] items-center justify-center overflow-hidden rounded-sm bg-sunken">
                {hasPreview(item) ? (
                  <img src={item.thumbnailUrl || item.url} alt={item.originalFilename} className="w-full h-full object-cover" />
                ) : item.type === 'VIDEO' ? (
                  <Video className="w-[var(--spacing-24)] h-[var(--spacing-24)] text-fg-3" strokeWidth={1.5} />
                ) : (
                  <Music className="w-[var(--spacing-24)] h-[var(--spacing-24)] text-fg-3" strokeWidth={1.5} />
                )}
                <span className="absolute bottom-[var(--spacing-4)] left-[var(--spacing-4)] inline-flex items-center h-[var(--spacing-20)] px-[var(--spacing-6)] rounded bg-surface/90 text-xs text-fg-2">
                  {typeLabel(item.type)}
                </span>
                <span className="absolute top-[var(--spacing-4)] right-[var(--spacing-4)] inline-flex items-center h-[var(--spacing-20)] px-[var(--spacing-6)] rounded bg-surface/90 font-mono text-xs text-fg-3 tabular-nums">
                  #{item.id}
                </span>
              </div>

              <div className="px-[var(--spacing-4)] pt-[var(--spacing-8)] flex-1 flex flex-col justify-between">
                <div>
                  <span className="block text-sm text-fg line-clamp-1" title={item.originalFilename}>
                    {item.originalFilename}
                  </span>
                  <span className="mt-[var(--spacing-2)] block text-xs text-fg-3">
                    <span className="font-mono tabular-nums">{sizeLabel(item.size)}</span> · {item.uploaderUsername}
                  </span>
                </div>

                <div className="mt-[var(--spacing-8)] pt-[var(--spacing-4)] border-t border-line flex items-center justify-between">
                  <button
                    type="button"
                    onClick={() => onCopySnippet(item)}
                    className={`${ui.btnGhost} ${ui.sm}`}
                    title="复制 Markdown 占位符"
                  >
                    <Copy className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                    引用
                  </button>

                  <div className="flex items-center">
                    <a
                      href={item.url}
                      target="_blank"
                      rel="noreferrer"
                      className={`${ui.btnGhost} ${ui.iconSm}`}
                      title="打开原文件"
                      aria-label="打开原文件"
                    >
                      <ExternalLink className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                    </a>
                    {canDelete && (
                      <button
                        type="button"
                        onClick={() => onDelete(item)}
                        className={`${ui.btnDangerGhost} ${ui.iconSm}`}
                        title="删除媒体"
                        aria-label="删除媒体"
                      >
                        <Trash2 className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                      </button>
                    )}
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div className={`${ui.card} overflow-hidden`}>
          <table className="w-full">
            <thead>
              <tr>
                <th className={ui.th}>文件</th>
                <th className={ui.th}>类型</th>
                <th className={ui.th}>大小</th>
                <th className={ui.th}>上传人</th>
                <th className={ui.th}>上传时间</th>
                <th className={`${ui.th} text-right`}>操作</th>
              </tr>
            </thead>
            <tbody>
              {data.items.map(item => (
                <tr key={item.id} className={ui.tr}>
                  <td className={ui.td}>
                    <div className="flex items-center gap-[var(--spacing-12)]">
                      <div className="w-[var(--spacing-40)] h-[var(--spacing-40)] rounded-md bg-raised overflow-hidden flex items-center justify-center shrink-0">
                        {hasPreview(item) ? (
                          <img src={item.thumbnailUrl || item.url} alt="" className="w-full h-full object-cover" />
                        ) : item.type === 'VIDEO' ? (
                          <Video className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
                        ) : (
                          <Music className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
                        )}
                      </div>
                      <div className="min-w-0">
                        <div className="text-fg line-clamp-1">{item.originalFilename}</div>
                        <div className={ui.mono}>#{item.id}</div>
                      </div>
                    </div>
                  </td>
                  <td className={ui.td}>
                    <span className={ui.tag}>{typeLabel(item.type)}</span>
                  </td>
                  <td className={`${ui.td} font-mono tabular-nums whitespace-nowrap`}>{sizeLabel(item.size)}</td>
                  <td className={`${ui.td} font-mono`}>{item.uploaderUsername}</td>
                  <td className={`${ui.td} tabular-nums whitespace-nowrap`}>{formatDateTime(item.createdAt)}</td>
                  <td className={`${ui.td} text-right`}>
                    <div className="inline-flex items-center gap-[var(--spacing-4)]">
                      <button type="button" onClick={() => onCopySnippet(item)} className={`${ui.btnGhost} ${ui.sm}`}>
                        复制引用
                      </button>
                      {canDelete && (
                        <button type="button" onClick={() => onDelete(item)} className={`${ui.btnDangerGhost} ${ui.sm}`}>
                          删除
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* 分页控制 */}
      {data.totalPages > 1 && (
        <div className="flex items-center justify-between gap-[var(--spacing-16)]">
          <span className="text-meta text-fg-3 tabular-nums">
            共 {data.total} 个素材 · 第 {data.page + 1} / {data.totalPages} 页
          </span>
          <div className="flex items-center gap-[var(--spacing-8)]">
            <button
              type="button"
              disabled={page <= 0}
              onClick={() => onPageChange(page - 1)}
              className={`${ui.btnSecondary} ${ui.sm}`}
            >
              <ArrowLeft className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              上一页
            </button>
            <button
              type="button"
              disabled={page >= data.totalPages - 1}
              onClick={() => onPageChange(page + 1)}
              className={`${ui.btnSecondary} ${ui.sm}`}
            >
              下一页
              <ArrowRight className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
            </button>
          </div>
        </div>
      )}
    </div>
  );
};

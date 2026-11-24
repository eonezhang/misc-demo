import React from 'react';
import type { MediaItem, MediaType } from '../../../entities/media';
import { ui } from '../../../shared/ui';
import { X, Search, Video, Music, Upload } from 'lucide-react';

interface MediaPickerViewProps {
  items: MediaItem[];
  loading: boolean;
  uploading: boolean;
  query: string;
  type: MediaType | '';
  showTypeFilter: boolean;
  onQueryChange: (query: string) => void;
  onTypeChange: (type: MediaType | '') => void;
  onUpload: (file: File) => void;
  onSelect: (media: MediaItem) => void;
  onClose: () => void;
}

const TYPE_LABEL: Record<MediaType, string> = {
  IMAGE: '图片',
  VIDEO: '视频',
  AUDIO: '音频',
};

export const MediaPickerView: React.FC<MediaPickerViewProps> = ({
  items,
  loading,
  uploading,
  query,
  type,
  showTypeFilter,
  onQueryChange,
  onTypeChange,
  onUpload,
  onSelect,
  onClose,
}) => {
  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) onUpload(file);
  };

  return (
    <div className={ui.overlay}>
      <div className={`${ui.dialog} max-w-4xl! overflow-hidden flex flex-col max-h-[85vh]`}>
        {/* 标题栏 */}
        <div className="px-[var(--spacing-24)] py-[var(--spacing-16)] border-b border-line flex items-center justify-between gap-[var(--spacing-16)]">
          <div>
            <h3 className={ui.cardTitle}>从媒体库选择素材</h3>
            <p className={`${ui.hint} mt-[var(--spacing-2)]`}>选取已上传的图片、视频或音频插入文章</p>
          </div>
          <button type="button" onClick={onClose} aria-label="关闭" className={`${ui.btnGhost} ${ui.icon} shrink-0`}>
            <X className="w-[18px] h-[18px]" strokeWidth={1.5} />
          </button>
        </div>

        {/* 筛选与快速上传工具条 */}
        <div className="px-[var(--spacing-24)] py-[var(--spacing-16)] bg-raised border-b border-line flex items-center justify-between gap-[var(--spacing-16)] flex-wrap">
          <div className="flex items-center gap-[var(--spacing-8)] flex-1 min-w-[200px]">
            <div className="relative flex-1">
              <Search
                className="absolute left-[var(--spacing-12)] top-[var(--spacing-4)]/2 -translate-y-[var(--spacing-4)]/2 w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3 pointer-events-none"
                strokeWidth={1.5}
              />
              <input
                type="text"
                placeholder="搜索文件名"
                aria-label="搜索文件名"
                value={query}
                onChange={e => onQueryChange(e.target.value)}
                className={`${ui.input} pl-[calc(var(--spacing)*36)]`}
              />
            </div>

            {showTypeFilter && (
              <select
                value={type}
                onChange={e => onTypeChange(e.target.value as MediaType | '')}
                aria-label="媒体类型"
                className={`${ui.input} w-auto! cursor-pointer`}
              >
                <option value="">全部类型</option>
                <option value="IMAGE">图片</option>
                <option value="VIDEO">视频</option>
                <option value="AUDIO">音频</option>
              </select>
            )}
          </div>

          <label className={`${ui.btnSecondary} shrink-0 ${uploading ? 'opacity-50 pointer-events-none' : ''}`}>
            <Upload className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
            <span>{uploading ? '上传中' : '上传新媒体'}</span>
            <input
              type="file"
              onChange={handleFileUpload}
              accept=".jpg,.jpeg,.png,.gif,.mp3,.wav,.mp4"
              className="sr-only"
              disabled={uploading}
            />
          </label>
        </div>

        {/* 媒体素材网格 */}
        <div className="p-[var(--spacing-24)] overflow-y-auto flex-1 min-h-[300px]">
          {loading ? (
            <div className={ui.empty}>正在加载媒体素材</div>
          ) : items.length === 0 ? (
            <div className={ui.empty}>暂无匹配的媒体文件，可在右上方上传</div>
          ) : (
            <div className="grid grid-cols-2 sm:grid-cols-4 md:grid-cols-5 gap-[var(--spacing-16)]">
              {items.map(item => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => onSelect(item)}
                  aria-label={`选用 ${item.originalFilename}`}
                  className="group rounded-xl border border-line bg-surface p-[var(--spacing-8)] text-left flex flex-col transition-colors duration-150 hover:border-forest hover:bg-forest-soft cursor-pointer"
                >
                  <div className="aspect-[4/3] rounded bg-raised overflow-hidden flex items-center justify-center relative">
                    {item.thumbnailUrl || (item.type === 'IMAGE' && item.url) ? (
                      <img src={item.thumbnailUrl || item.url} alt={item.originalFilename} className="w-full h-full object-cover" />
                    ) : item.type === 'VIDEO' ? (
                      <Video className="w-[var(--spacing-24)] h-[var(--spacing-24)] text-fg-3" strokeWidth={1.5} />
                    ) : (
                      <Music className="w-[var(--spacing-24)] h-[var(--spacing-24)] text-fg-3" strokeWidth={1.5} />
                    )}
                    <span className="absolute bottom-[var(--spacing-4)] left-[var(--spacing-4)] inline-flex items-center h-[var(--spacing-20)] px-[var(--spacing-6)] rounded bg-surface/90 text-xs text-fg-2">
                      {TYPE_LABEL[item.type] ?? item.type}
                    </span>
                  </div>

                  <div className="px-[var(--spacing-4)] pt-[var(--spacing-8)] flex-1 flex flex-col justify-between">
                    <span className="block text-sm text-fg line-clamp-1" title={item.originalFilename}>
                      {item.originalFilename}
                    </span>
                    <span className="mt-[var(--spacing-2)] font-mono text-xs text-fg-3 tabular-nums">#{item.id}</span>
                  </div>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

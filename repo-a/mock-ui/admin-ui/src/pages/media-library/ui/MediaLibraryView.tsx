import React, { useState } from 'react';
import type { MediaItem } from '../../../entities/media';
import type { PageResponse } from '../../../shared/api';
import { ToastContainer, type ToastMessage } from '../../../shared/ui';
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

  const handleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const input = e.target;
    const file = input.files?.[0];
    if (!file) return;
    if (await onUpload(file)) input.value = '';
  };

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      {/* 头部与上传 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Media Library / 素材托管中心
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            媒体素材库
          </h1>
          <p className="text-xs text-[#718573] mt-1">
            服务端流式落盘与缩略图生成，Nginx 高性能直出，正文使用统一 media:// 占位引用
          </p>
        </div>

        {canUpload && (
          <label className="inline-flex items-center gap-2 bg-forest hover:bg-forest-dark text-white px-5 py-2.5 rounded-xl text-xs font-semibold shadow cursor-pointer transition-colors shrink-0">
            <Upload className="w-4 h-4" />
            <span>{uploading ? '正在流式上传...' : '上传新素材'}</span>
            <input
              type="file"
              onChange={handleUpload}
              accept=".jpg,.jpeg,.png,.gif,.mp3,.wav,.mp4"
              className="hidden"
              disabled={uploading}
            />
          </label>
        )}
      </div>

      {/* 筛选与检索工具栏 */}
      <div className="bg-white p-4 rounded-2xl border border-[#e1e9db] flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between text-xs">
        <div className="flex items-center gap-2 flex-1">
          <div className="flex items-center gap-2 bg-[#f4f7f0] px-3 py-2 rounded-xl border border-[#dce5da] flex-1 max-w-sm">
            <Search className="w-3.5 h-3.5 text-[#738875]" />
            <input
              type="search"
              placeholder="搜索原始文件名..."
              value={searchQuery}
              onChange={e => onSearchQueryChange(e.target.value)}
              className="w-full bg-transparent outline-none text-ink"
            />
          </div>

          <select
            value={type}
            onChange={e => onTypeChange(e.target.value)}
            className="bg-[#f4f7f0] border border-[#dce5da] rounded-xl px-3 py-2 text-ink outline-none cursor-pointer"
          >
            <option value="">全部类型 (All)</option>
            <option value="IMAGE">图片 (jpg, png, gif)</option>
            <option value="VIDEO">视频 (mp4)</option>
            <option value="AUDIO">音频 (mp3, wav)</option>
          </select>
        </div>

        {/* 视图模式切换 */}
        <div className="flex items-center bg-[#f4f7f0] border border-[#dce5da] rounded-xl p-1 gap-1">
          <button
            type="button"
            onClick={() => setViewMode('card')}
            className={`p-1.5 rounded-lg text-xs ${
              viewMode === 'card' ? 'bg-white shadow text-forest' : 'text-[#8ba08e]'
            }`}
          >
            <LayoutGrid className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={() => setViewMode('list')}
            className={`p-1.5 rounded-lg text-xs ${
              viewMode === 'list' ? 'bg-white shadow text-forest' : 'text-[#8ba08e]'
            }`}
          >
            <List className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* 媒体展示 */}
      {loading ? (
        <div className="py-24 text-center text-xs text-[#738875]">正在加载素材库...</div>
      ) : data.items.length === 0 ? (
        <div className="py-20 text-center bg-white rounded-2xl border border-[#e2e9dc] p-8 text-xs text-[#778d79]">
          暂无匹配的媒体文件，请直接在右上角上传素材。
        </div>
      ) : viewMode === 'card' ? (
        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6 gap-4">
          {data.items.map(item => (
            <div
              key={item.id}
              className="group bg-white rounded-xl border border-[#e2e8df] overflow-hidden hover:shadow-md hover:border-forest transition-all flex flex-col"
            >
              <div className="aspect-square bg-[#edf3eb] relative overflow-hidden flex items-center justify-center">
                {item.thumbnailUrl || (item.type === 'IMAGE' && item.url) ? (
                  <img
                    src={item.thumbnailUrl || item.url}
                    alt={item.originalFilename}
                    className="w-full h-full object-cover group-hover:scale-105 transition-transform"
                  />
                ) : item.type === 'VIDEO' ? (
                  <Video className="w-10 h-10 text-forest" />
                ) : (
                  <Music className="w-10 h-10 text-forest" />
                )}
                <span className="absolute bottom-1.5 left-1.5 text-[9px] font-bold bg-black/60 text-white px-1.5 py-0.5 rounded backdrop-blur">
                  {item.type}
                </span>
                <span className="absolute top-1.5 right-1.5 text-[9px] font-mono bg-white/80 text-ink px-1 rounded shadow">
                  #{item.id}
                </span>
              </div>

              <div className="p-2.5 flex-1 flex flex-col justify-between text-xs">
                <div>
                  <span className="font-semibold text-ink line-clamp-1 block" title={item.originalFilename}>
                    {item.originalFilename}
                  </span>
                  <span className="text-[10px] text-[#869988] block mt-0.5">
                    {(item.size / 1024).toFixed(0)} KB · {item.uploaderUsername}
                  </span>
                </div>

                <div className="pt-2 mt-2 border-t border-[#f0f4ee] flex items-center justify-between">
                  <button
                    type="button"
                    onClick={() => onCopySnippet(item)}
                    className="text-[11px] text-forest hover:underline inline-flex items-center gap-1 font-semibold"
                    title="复制 Markdown 占位符"
                  >
                    <Copy className="w-3 h-3" /> 引用
                  </button>

                  <div className="flex items-center gap-1.5">
                    <a
                      href={item.url}
                      target="_blank"
                      rel="noreferrer"
                      className="text-[#718573] hover:text-ink p-1"
                      title="打开原文件"
                    >
                      <ExternalLink className="w-3.5 h-3.5" />
                    </a>
                    {canDelete && (
                      <button
                        type="button"
                        onClick={() => onDelete(item)}
                        className="text-red-600 hover:text-red-800 p-1"
                        title="删除媒体"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div className="bg-white rounded-2xl border border-[#e1e9db] overflow-hidden shadow-sm">
          <table className="w-full text-left text-xs text-ink">
            <thead className="bg-[#f7f9f5] border-b border-[#e5ece2] text-[#6e8271] font-semibold">
              <tr>
                <th className="py-3 px-4">素材预览 / 原始文件名</th>
                <th className="py-3 px-4">媒体类型</th>
                <th className="py-3 px-4">大小</th>
                <th className="py-3 px-4">上传人</th>
                <th className="py-3 px-4">上传时间</th>
                <th className="py-3 px-4 text-right">操作</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#edf3eb]">
              {data.items.map(item => (
                <tr key={item.id} className="hover:bg-[#fafbf9]">
                  <td className="py-3 px-4 flex items-center gap-3">
                    <div className="w-10 h-10 rounded-lg bg-[#edf3eb] overflow-hidden flex items-center justify-center shrink-0">
                      {item.thumbnailUrl || (item.type === 'IMAGE' && item.url) ? (
                        <img src={item.thumbnailUrl || item.url} alt="" className="w-full h-full object-cover" />
                      ) : (
                        <span className="text-xs font-mono font-bold text-forest">#{item.id}</span>
                      )}
                    </div>
                    <div>
                      <div className="font-semibold text-ink line-clamp-1">{item.originalFilename}</div>
                      <div className="text-[10px] text-[#869988] font-mono">ID: #{item.id}</div>
                    </div>
                  </td>
                  <td className="py-3 px-4 font-bold text-[10px] text-terracotta">{item.type}</td>
                  <td className="py-3 px-4 text-[#718573]">{(item.size / 1024).toFixed(0)} KB</td>
                  <td className="py-3 px-4 text-[#718573] font-mono">{item.uploaderUsername}</td>
                  <td className="py-3 px-4 text-[#869988]">{new Date(item.createdAt).toLocaleString()}</td>
                  <td className="py-3 px-4 text-right space-x-2">
                    <button
                      type="button"
                      onClick={() => onCopySnippet(item)}
                      className="text-forest hover:underline font-semibold"
                    >
                      复制引用
                    </button>
                    {canDelete && (
                      <button
                        type="button"
                        onClick={() => onDelete(item)}
                        className="text-red-600 hover:underline font-semibold"
                      >
                        删除
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* 分页控制 */}
      {data.totalPages > 1 && (
        <div className="p-4 bg-white rounded-xl border border-[#e2ebd9] flex items-center justify-between text-xs text-[#718573]">
          <span>
            共 {data.total} 个素材 · 当前第 {data.page + 1} / {data.totalPages} 页
          </span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={page <= 0}
              onClick={() => onPageChange(page - 1)}
              className="px-3 py-1.5 rounded-lg border border-[#d6e0d3] bg-white disabled:opacity-40"
            >
              <ArrowLeft className="w-3.5 h-3.5 inline mr-1" /> 上一页
            </button>
            <button
              type="button"
              disabled={page >= data.totalPages - 1}
              onClick={() => onPageChange(page + 1)}
              className="px-3 py-1.5 rounded-lg border border-[#d6e0d3] bg-white disabled:opacity-40"
            >
              下一页 <ArrowRight className="w-3.5 h-3.5 inline ml-1" />
            </button>
          </div>
        </div>
      )}
    </div>
  );
};

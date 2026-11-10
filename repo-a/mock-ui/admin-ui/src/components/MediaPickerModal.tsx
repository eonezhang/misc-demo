import React, { useState, useEffect } from 'react';
import { adminApi } from '../api/client';
import { MediaItem } from '../api/types';
import { X, Search, Video, Music, Upload, Check } from 'lucide-react';

interface MediaPickerModalProps {
  siteCode: string;
  isOpen: boolean;
  onClose: () => void;
  onSelect: (media: MediaItem) => void;
  filterType?: 'IMAGE' | 'VIDEO' | 'AUDIO';
}

export const MediaPickerModal: React.FC<MediaPickerModalProps> = ({
  siteCode,
  isOpen,
  onClose,
  onSelect,
  filterType,
}) => {
  const [items, setItems] = useState<MediaItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [query, setQuery] = useState('');
  const [type, setType] = useState<string>(filterType || '');
  const [uploading, setUploading] = useState(false);

  useEffect(() => {
    if (!isOpen) return;
    setLoading(true);
    adminApi
      .getMedia(siteCode, {
        type: (type || undefined) as 'IMAGE' | 'VIDEO' | 'AUDIO' | undefined,
        q: query || undefined,
        size: 30,
      })
      .then(res => {
        setItems(res.items);
        setLoading(false);
      })
      .catch(() => setLoading(false));
  }, [isOpen, siteCode, type, query]);

  if (!isOpen) return null;

  const handleFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      setUploading(true);
      const uploaded = await adminApi.uploadMedia(siteCode, file);
      setItems(prev => [uploaded, ...prev]);
      onSelect(uploaded);
      onClose();
    } catch (err: unknown) {
      alert((err as Error).message || '上传失败');
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
      <div className="bg-white rounded-2xl shadow-2xl max-w-4xl w-full border border-[#d8e2d4] overflow-hidden flex flex-col max-h-[85vh]">
        {/* 标题栏 */}
        <div className="p-4 px-6 border-b border-[#e5ece1] flex items-center justify-between">
          <div>
            <h3 className="font-semibold text-ink text-base">从媒体库选择素材</h3>
            <p className="text-xs text-[#788c7b] mt-0.5">选取已上传的图片、视频或音频资产插入文章</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-lg hover:bg-forest-soft text-[#738576]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* 筛选与快速上传工具条 */}
        <div className="p-4 px-6 bg-[#f7f9f5] border-b border-[#e7eee4] flex items-center justify-between gap-4 flex-wrap">
          <div className="flex items-center gap-2 flex-1 min-w-[200px]">
            <div className="flex items-center gap-2 bg-white px-3 py-1.5 rounded-lg border border-[#d8e1d5] flex-1 text-xs">
              <Search className="w-3.5 h-3.5 text-[#7c907f]" />
              <input
                type="text"
                placeholder="搜索原始文件名..."
                value={query}
                onChange={e => setQuery(e.target.value)}
                className="w-full bg-transparent outline-none text-ink"
              />
            </div>

            {!filterType && (
              <select
                value={type}
                onChange={e => setType(e.target.value)}
                className="bg-white text-xs px-2.5 py-1.5 rounded-lg border border-[#d8e1d5] outline-none text-ink"
              >
                <option value="">全部类型</option>
                <option value="IMAGE">图片</option>
                <option value="VIDEO">视频</option>
                <option value="AUDIO">音频</option>
              </select>
            )}
          </div>

          <label className="inline-flex items-center gap-1.5 bg-forest hover:bg-forest-dark text-white text-xs font-semibold px-4 py-2 rounded-lg cursor-pointer transition-colors shrink-0">
            <Upload className="w-3.5 h-3.5" />
            <span>{uploading ? '上传中...' : '上传新媒体'}</span>
            <input
              type="file"
              onChange={handleFileUpload}
              accept=".jpg,.jpeg,.png,.gif,.mp3,.wav,.mp4"
              className="hidden"
              disabled={uploading}
            />
          </label>
        </div>

        {/* 媒体素材网格 */}
        <div className="p-6 overflow-y-auto flex-1 min-h-[300px]">
          {loading ? (
            <div className="py-20 text-center text-xs text-[#738776]">正在加载媒体素材...</div>
          ) : items.length === 0 ? (
            <div className="py-20 text-center text-xs text-[#758a78]">
              暂无匹配的媒体文件，请直接在右上方上传。
            </div>
          ) : (
            <div className="grid grid-cols-2 sm:grid-cols-4 md:grid-cols-5 gap-3.5">
              {items.map(item => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    onSelect(item);
                    onClose();
                  }}
                  className="group relative rounded-xl border border-[#dfe7dc] bg-white overflow-hidden text-left hover:border-forest hover:shadow-md transition-all flex flex-col"
                >
                  <div className="aspect-[4/3] bg-[#edf3eb] overflow-hidden flex items-center justify-center relative">
                    {item.thumbnailUrl || (item.type === 'IMAGE' && item.url) ? (
                      <img
                        src={item.thumbnailUrl || item.url}
                        alt={item.originalFilename}
                        className="w-full h-full object-cover group-hover:scale-105 transition-transform"
                      />
                    ) : item.type === 'VIDEO' ? (
                      <Video className="w-8 h-8 text-[#6c8571]" />
                    ) : (
                      <Music className="w-8 h-8 text-[#6c8571]" />
                    )}
                    <span className="absolute bottom-1.5 left-1.5 text-[9px] font-bold bg-black/60 text-white px-1.5 py-0.5 rounded backdrop-blur">
                      {item.type}
                    </span>
                  </div>

                  <div className="p-2 flex-1 flex flex-col justify-between">
                    <span className="text-xs font-semibold text-ink line-clamp-1 block" title={item.originalFilename}>
                      {item.originalFilename}
                    </span>
                    <span className="text-[10px] text-[#8ea090] mt-1 font-mono">
                      ID: #{item.id}
                    </span>
                  </div>

                  <div className="absolute inset-0 bg-forest/20 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center">
                    <span className="bg-white text-forest text-xs font-bold px-3 py-1 rounded-full shadow flex items-center gap-1">
                      <Check className="w-3.5 h-3.5" /> 选用
                    </span>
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

import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { adminApi } from '../api/client';
import { AdminArticle } from '../api/types';
import { StatusBadge } from '../components/StatusBadge';
import {
  FileText,
  CheckCircle2,
  Clock,
  Image as ImageIcon,
  PenTool,
  ArrowRight,
  ExternalLink,
} from 'lucide-react';

export const DashboardPage: React.FC = () => {
  const { currentSite, identity } = useAuth();

  const [inReviewCount, setInReviewCount] = useState<number>(0);
  const [draftCount, setDraftCount] = useState<number>(0);
  const [approvedCount, setApprovedCount] = useState<number>(0);
  const [mediaCount, setMediaCount] = useState<number>(0);
  const [recentQueue, setRecentQueue] = useState<AdminArticle[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setLoading(true);

    Promise.allSettled([
      adminApi.getArticleQueue(currentSite, { status: 'IN_REVIEW', size: 5 }),
      adminApi.getArticleQueue(currentSite, { status: 'DRAFT', size: 1 }),
      adminApi.getArticleQueue(currentSite, { status: 'APPROVED', size: 1 }),
      adminApi.getMedia(currentSite, { size: 1 }),
    ]).then(([inReviewRes, draftRes, approvedRes, mediaRes]) => {
      if (!active) return;
      if (inReviewRes.status === 'fulfilled') {
        setInReviewCount(inReviewRes.value.total);
        setRecentQueue(inReviewRes.value.items);
      }
      if (draftRes.status === 'fulfilled') setDraftCount(draftRes.value.total);
      if (approvedRes.status === 'fulfilled') setApprovedCount(approvedRes.value.total);
      if (mediaRes.status === 'fulfilled') setMediaCount(mediaRes.value.total);
      setLoading(false);
    });

    return () => {
      active = false;
    };
  }, [currentSite]);

  return (
    <div className="space-y-8">
      {/* 头部欢迎条 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 border-b border-[#e2e8df] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Workspace Overview / 工作概览
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            欢迎回来，{identity?.username}。
          </h1>
          <p className="text-xs text-[#718575] mt-1">
            当前正在管理站点 <strong className="text-forest-dark font-semibold font-mono">[{currentSite}]</strong> 的内容与配置。
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <Link
            to="/articles/new"
            className="inline-flex items-center gap-1.5 bg-forest hover:bg-forest-dark text-white px-4 py-2 rounded-xl text-xs font-semibold shadow transition-colors"
          >
            <PenTool className="w-3.5 h-3.5" />
            <span>撰写新文章</span>
          </Link>
          <a
            href={`http://localhost:5173/?site=${encodeURIComponent(currentSite)}`}
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-1.5 bg-white border border-[#d6e0d3] hover:bg-forest-soft text-[#496350] px-3.5 py-2 rounded-xl text-xs font-semibold transition-colors"
          >
            <span>前台预览</span>
            <ExternalLink className="w-3.5 h-3.5" />
          </a>
        </div>
      </div>

      {/* 数据概览卡片 */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white p-5 rounded-2xl border border-[#e1e9dc] shadow-sm">
          <div className="flex items-center justify-between text-xs text-[#718574] mb-3">
            <span>待审核稿件</span>
            <span className="p-2 rounded-xl bg-blue-50 text-blue-700">
              <Clock className="w-4 h-4" />
            </span>
          </div>
          <div className="text-3xl font-bold font-serif text-ink">
            {loading ? '-' : inReviewCount}
          </div>
          <p className="text-[11px] text-[#8ea090] mt-1">等待审核裁决上线</p>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-[#e1e9dc] shadow-sm">
          <div className="flex items-center justify-between text-xs text-[#718574] mb-3">
            <span>已通过 / 上线</span>
            <span className="p-2 rounded-xl bg-green-50 text-green-700">
              <CheckCircle2 className="w-4 h-4" />
            </span>
          </div>
          <div className="text-3xl font-bold font-serif text-ink">
            {loading ? '-' : approvedCount}
          </div>
          <p className="text-[11px] text-[#8ea090] mt-1">读者前台可见内容</p>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-[#e1e9dc] shadow-sm">
          <div className="flex items-center justify-between text-xs text-[#718574] mb-3">
            <span>草稿箱</span>
            <span className="p-2 rounded-xl bg-[#f0f4ee] text-[#557159]">
              <FileText className="w-4 h-4" />
            </span>
          </div>
          <div className="text-3xl font-bold font-serif text-ink">
            {loading ? '-' : draftCount}
          </div>
          <p className="text-[11px] text-[#8ea090] mt-1">创作中尚未送审</p>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-[#e1e9dc] shadow-sm">
          <div className="flex items-center justify-between text-xs text-[#718574] mb-3">
            <span>媒体素材</span>
            <span className="p-2 rounded-xl bg-amber-50 text-amber-700">
              <ImageIcon className="w-4 h-4" />
            </span>
          </div>
          <div className="text-3xl font-bold font-serif text-ink">
            {loading ? '-' : mediaCount}
          </div>
          <p className="text-[11px] text-[#8ea090] mt-1">图片、音视频托管文件</p>
        </div>
      </div>

      {/* 待审任务队列与快捷通道 */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* 左侧待审队列列表 */}
        <div className="lg:col-span-2 bg-white rounded-2xl border border-[#e2ebd9] p-6 shadow-sm space-y-4">
          <div className="flex items-center justify-between border-b border-[#edf3ea] pb-4">
            <div>
              <h2 className="font-serif font-bold text-lg text-ink">最近待审任务</h2>
              <p className="text-xs text-[#778b7a]">按提审时间倒序排列的审校队列</p>
            </div>
            <Link
              to="/reviews"
              className="text-xs font-semibold text-forest hover:underline flex items-center gap-1"
            >
              <span>进入完整审校台</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </Link>
          </div>

          {loading ? (
            <div className="py-12 text-center text-xs text-[#8da090]">正在加载审校任务...</div>
          ) : recentQueue.length === 0 ? (
            <div className="py-12 text-center text-xs text-[#778c7a] bg-[#f8faf6] rounded-xl border border-dashed border-[#dce5d8]">
              当前没有待审核的内容，所有稿件已处理完毕。
            </div>
          ) : (
            <div className="divide-y divide-[#edf2ea]">
              {recentQueue.map(item => (
                <div key={item.id} className="py-3.5 flex items-center justify-between gap-4">
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2 mb-1">
                      <span className="text-xs font-bold text-ink truncate">{item.title}</span>
                      <StatusBadge publicationState={item.publicationState} reviewState={item.reviewState} />
                    </div>
                    <div className="text-[11px] text-[#7d9180] flex items-center gap-3">
                      <span>作者: {item.authorUsername}</span>
                      <span>·</span>
                      <span>栏目: {item.columnName || item.columnId || '未分配'}</span>
                      <span>·</span>
                      <span>更新时间: {new Date(item.updatedAt).toLocaleString()}</span>
                    </div>
                  </div>

                  <Link
                    to={`/reviews`}
                    className="shrink-0 text-xs font-semibold bg-[#eef4ec] hover:bg-forest text-forest hover:text-white px-3 py-1.5 rounded-lg transition-colors"
                  >
                    审校 ↗
                  </Link>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* 右侧常用操作与须知 */}
        <div className="space-y-4">
          <div className="bg-white rounded-2xl border border-[#e2ebd9] p-6 shadow-sm space-y-4">
            <h3 className="font-serif font-bold text-base text-ink">快速操作入口</h3>
            <div className="space-y-2 text-xs">
              <Link
                to="/articles/new"
                className="flex items-center justify-between p-3 rounded-xl border border-[#e7eee4] hover:bg-forest-soft transition-colors font-medium text-ink"
              >
                <div className="flex items-center gap-2.5">
                  <span className="p-1.5 bg-[#edf4ea] text-forest rounded-lg">＋</span>
                  <span>撰写文章草稿</span>
                </div>
                <ArrowRight className="w-3.5 h-3.5 text-[#8da090]" />
              </Link>

              <Link
                to="/media"
                className="flex items-center justify-between p-3 rounded-xl border border-[#e7eee4] hover:bg-forest-soft transition-colors font-medium text-ink"
              >
                <div className="flex items-center gap-2.5">
                  <span className="p-1.5 bg-[#edf4ea] text-forest rounded-lg">▣</span>
                  <span>上传与整理素材</span>
                </div>
                <ArrowRight className="w-3.5 h-3.5 text-[#8da090]" />
              </Link>

              <Link
                to="/columns"
                className="flex items-center justify-between p-3 rounded-xl border border-[#e7eee4] hover:bg-forest-soft transition-colors font-medium text-ink"
              >
                <div className="flex items-center gap-2.5">
                  <span className="p-1.5 bg-[#edf4ea] text-forest rounded-lg">▧</span>
                  <span>配置站点栏目树</span>
                </div>
                <ArrowRight className="w-3.5 h-3.5 text-[#8da090]" />
              </Link>
            </div>
          </div>

          <div className="bg-[#f2f6ee] rounded-2xl border border-[#dfe8dc] p-5 text-xs text-[#5f7462] space-y-2">
            <h4 className="font-bold text-forest-dark">业务规则提示</h4>
            <ul className="list-disc list-inside space-y-1 text-[11px] leading-relaxed">
              <li><strong>自审自批硬禁令</strong>：作者不能审核自己提交的文章。</li>
              <li><strong>审核即发布</strong>：审核人 Approve 即可将稿件立即上线或设定未来预约时刻。</li>
              <li><strong>乐观锁保护</strong>：修改文章与审核裁决均受版本号校验防并发覆盖。</li>
            </ul>
          </div>
        </div>
      </div>
    </div>
  );
};

import React, { useEffect, useState, useCallback } from 'react';
import { useAuth } from '../context/AuthContext';
import { adminApi, AdminApiError } from '../api/client';
import { AdminArticle, ArticleDiff, ReviewRecord } from '../api/types';
import { ArticleDiffPanel } from '../components/ArticleDiffPanel';
import { ToastContainer, ToastMessage } from '../components/Toast';
import {
  CheckCircle2,
  User,
  History,
  Calendar,
  X,
  ShieldAlert,
} from 'lucide-react';

export const ReviewQueuePage: React.FC = () => {
  const { currentSite, identity } = useAuth();

  const [queue, setQueue] = useState<AdminArticle[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);
  const [selectedArticle, setSelectedArticle] = useState<AdminArticle | null>(null);
  const [reviewRecords, setReviewRecords] = useState<ReviewRecord[]>([]);
  const [articleDiff, setArticleDiff] = useState<ArticleDiff | null>(null);
  const [diffLoading, setDiffLoading] = useState(false);
  const [diffError, setDiffError] = useState<string | null>(null);

  // 裁决表单
  const [decision, setDecision] = useState<'APPROVE' | 'REJECT'>('APPROVE');
  const [rejectReason, setRejectReason] = useState('');
  const [scheduleMode, setScheduleMode] = useState<'NOW' | 'SCHEDULED'>('NOW');
  const [publishAtDate, setPublishAtDate] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), 4000);
  };

  const fetchQueue = useCallback(() => {
    setLoading(true);
    adminApi
      .getArticleQueue(currentSite, {
        status: 'IN_REVIEW',
        sort: '-submittedAt',
        size: 50,
      })
      .then(res => {
        setQueue(res.items);
        setTotal(res.total);
        setLoading(false);
      })
      .catch((err: unknown) => {
        addToast('error', (err as Error).message || '获取审校队列失败');
        setLoading(false);
      });
  }, [currentSite]);

  useEffect(() => {
    fetchQueue();
  }, [fetchQueue]);

  // 打开审核抽屉
  const handleOpenReview = async (art: AdminArticle) => {
    setSelectedArticle(art);
    setDecision('APPROVE');
    setRejectReason('');
    setScheduleMode('NOW');
    setPublishAtDate('');
    setArticleDiff(null);
    setDiffError(null);
    setDiffLoading(true);
    const recordsPromise = adminApi.getReviewRecords(currentSite, art.id);
    const diffPromise = adminApi.getArticleDiff(currentSite, art.id);
    recordsPromise
      .then(records => setReviewRecords(records))
      .catch(() => setReviewRecords([]));
    diffPromise
      .then(diff => setArticleDiff(diff))
      .catch((err: unknown) => setDiffError((err as Error).message || '当前无法加载版本差异'))
      .finally(() => setDiffLoading(false));
  };

  // 提交审核裁决
  const handleExecuteDecision = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedArticle) return;

    if (decision === 'REJECT' && !rejectReason.trim()) {
      addToast('warning', '打回稿件时必须填写打回理由');
      return;
    }

    let isoUtcPublishAt: string | undefined = undefined;
    if (decision === 'APPROVE' && scheduleMode === 'SCHEDULED') {
      if (!publishAtDate) {
        addToast('warning', '请选择预约发布的日期和时间');
        return;
      }
      isoUtcPublishAt = new Date(publishAtDate).toISOString();
    }

    setSubmitting(true);
    try {
      await adminApi.reviewArticle(currentSite, selectedArticle.id, {
        expectedVersion: selectedArticle.version,
        decision,
        reason: decision === 'REJECT' ? rejectReason.trim() : undefined,
        publishAt: isoUtcPublishAt,
      });

      addToast(
        'success',
        decision === 'APPROVE'
          ? scheduleMode === 'SCHEDULED'
            ? `已通过审核，文章将于 ${new Date(publishAtDate).toLocaleString()} 预约上线`
            : `审核通过！文章已立即发布上线`
          : `已打回稿件，附带理由已反馈至作者`
      );

      setSelectedArticle(null);
      fetchQueue();
    } catch (err: unknown) {
      if (err instanceof AdminApiError && err.code === 'SELF_REVIEW_FORBIDDEN') {
        addToast('error', '系统硬性禁止自审自批：作者不能审核自己提交的文章！');
      } else if (err instanceof AdminApiError && err.status === 409) {
        addToast('error', '并发冲突 (409)：该稿件已被他人审核处理！');
      } else {
        addToast('error', (err as Error).message || '执行审核失败');
      }
    } finally {
      setSubmitting(false);
    }
  };

  const isSelfAudit = selectedArticle && identity != null && identity.staffAccountId === selectedArticle.authorId;

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={id => setToasts(t => t.filter(x => x.id !== id))} />

      {/* 头部 */}
      <div className="border-b border-[#e2ebd9] pb-6">
        <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
          Review Queue / 审核工作台
        </p>
        <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
          待审任务队列
        </h1>
        <p className="text-xs text-[#718573] mt-1">
          按提审时间倒序排列。审核人在此对送审稿件进行内容冻结审校与发布裁决。
        </p>
      </div>

      {/* 待审队列列表 */}
      <div className="bg-white rounded-2xl border border-[#e1e9db] overflow-hidden shadow-sm">
        <div className="p-4 bg-[#f8faf6] border-b border-[#e5ebe0] flex items-center justify-between text-xs text-[#708472]">
          <span className="font-semibold text-ink">
            待处理任务清单 ({total} 项)
          </span>
          <span>系统硬性执行“自审自批禁令”与“审核即发布”</span>
        </div>

        {loading ? (
          <div className="py-20 text-center text-xs text-[#7a8e7d]">正在加载待审任务...</div>
        ) : queue.length === 0 ? (
          <div className="py-20 text-center text-xs text-[#738875] space-y-1">
            <CheckCircle2 className="w-8 h-8 text-forest mx-auto mb-2" />
            <p className="font-bold text-ink">当前没有待审核的文章</p>
            <p className="text-[#8ca08f]">所有提交的稿件均已审核处理完毕。</p>
          </div>
        ) : (
          <div className="divide-y divide-[#edf2ea]">
            {queue.map(item => {
              const isMine = identity != null && identity.staffAccountId === item.authorId;
              return (
                <div
                  key={item.id}
                  className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 hover:bg-[#fafbf9] transition-colors"
                >
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="text-sm font-serif font-bold text-ink">
                        {item.title}
                      </span>
                      <span className="text-[10px] bg-blue-50 text-blue-700 px-2 py-0.5 rounded-full font-bold border border-blue-200">
                        待审 ◷
                      </span>
                      {item.publicationType && (
                        <span className="text-[10px] bg-purple-50 text-purple-700 px-2 py-0.5 rounded-full font-bold border border-purple-200">
                          {item.publicationType === 'INITIAL_PUBLICATION' ? '首次发布' : item.publicationType === 'CONTENT_UPDATE' ? '线上内容更新' : '重新发布'}
                        </span>
                      )}
                      {isMine && (
                        <span className="text-[10px] bg-amber-50 text-amber-700 px-2 py-0.5 rounded-full font-bold border border-amber-200">
                          本人提交 (禁止自审)
                        </span>
                      )}
                    </div>

                    <div className="text-xs text-[#6e8271] line-clamp-1">
                      {item.summary || '无摘要导语'}
                    </div>

                    <div className="flex items-center gap-4 text-[11px] text-[#869988] pt-1">
                      <span className="flex items-center gap-1">
                        <User className="w-3.5 h-3.5" /> 作者: {item.authorUsername}
                      </span>
                      <span>栏目: {item.columnName || item.columnId}</span>
                      <span>最后更新: {new Date(item.updatedAt).toLocaleString()}</span>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => handleOpenReview(item)}
                    className="shrink-0 bg-forest hover:bg-forest-dark text-white px-5 py-2.5 rounded-xl text-xs font-semibold shadow transition-colors"
                  >
                    开始审校 ↗
                  </button>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* 审校详情与裁决抽屉 Modal */}
      {selectedArticle && (
        <div className="fixed inset-0 z-50 flex items-center justify-end bg-black/50 backdrop-blur-sm">
          <div className="bg-white w-full max-w-3xl h-full shadow-2xl flex flex-col border-l border-[#dce5d8] overflow-hidden">
            {/* 抽屉头部 */}
            <div className="p-5 border-b border-[#e5ebe0] flex items-center justify-between bg-[#f8faf6]">
              <div>
                <span className="text-[10px] font-bold text-terracotta uppercase tracking-wider">
                  Review Station / 审校裁决台
                </span>
                <h3 className="font-serif font-bold text-lg text-ink truncate max-w-lg">
                  {selectedArticle.title}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setSelectedArticle(null)}
                className="p-1.5 rounded-lg text-[#718573] hover:bg-forest-soft"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* 抽屉滚动内容 */}
            <div className="flex-1 overflow-y-auto p-6 space-y-6">
              {/* 自审自批警示 */}
              {isSelfAudit && (
                <div className="p-4 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900 flex items-start gap-2.5">
                  <ShieldAlert className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
                  <div>
                    <strong className="font-bold">自审自批硬性限制提示：</strong>
                    <p className="mt-0.5">
                      您是本文的作者（{selectedArticle.authorUsername}）。系统在领域层与安全层硬性禁止作者审核自己提交的内容，以确保审核独立性。
                    </p>
                  </div>
                </div>
              )}

              {/* 关键元数据卡片 */}
              <div className="p-4 rounded-xl bg-[#f2f6ee] border border-[#dee8da] grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
                <div>
                  <span className="text-[#788e7a] block text-[11px]">作者账号</span>
                  <span className="font-semibold text-ink font-mono">{selectedArticle.authorUsername}</span>
                </div>
                <div>
                  <span className="text-[#788e7a] block text-[11px]">所属栏目</span>
                  <span className="font-semibold text-ink">{selectedArticle.columnName || '未分配'}</span>
                </div>
                <div>
                  <span className="text-[#788e7a] block text-[11px]">可见性策略</span>
                  <span className="font-semibold text-ink">{selectedArticle.accessPolicy}</span>
                </div>
                <div>
                  <span className="text-[#788e7a] block text-[11px]">乐观锁版本</span>
                  <span className="font-semibold text-ink font-mono">v{selectedArticle.version}</span>
                </div>
              </div>

              {/* 线上版本与活动 Revision */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div className="rounded-xl border border-[#e2e9df] bg-white p-4">
                  <div className="flex items-center justify-between text-[11px] font-bold text-ink">
                    <span>当前线上版本</span>
                    <span className="font-mono text-[#718573]">
                      {selectedArticle.publishedVersion ? `v${selectedArticle.publishedVersion.version}` : '无线上基准'}
                    </span>
                  </div>
                  {selectedArticle.publishedVersion ? (
                    <div className="mt-2 space-y-1 text-[11px] text-[#657968]">
                      <div className="font-semibold text-ink line-clamp-2">{selectedArticle.publishedVersion.title}</div>
                      <div>发布状态：线上可见</div>
                      <div>最后修改：{selectedArticle.publishedVersion.lastModifiedBy || '—'}</div>
                    </div>
                  ) : (
                    <div className="mt-2 text-[11px] text-[#829385]">首次发布，所有内容均为新增。</div>
                  )}
                </div>
                <div className="rounded-xl border border-[#d9eadb] bg-[#f7fbf7] p-4">
                  <div className="flex items-center justify-between text-[11px] font-bold text-forest-dark">
                    <span>待审核 Revision</span>
                    <span className="font-mono">{selectedArticle.activeRevision ? `v${selectedArticle.activeRevision.version}` : `v${selectedArticle.version}`}</span>
                  </div>
                  <div className="mt-2 space-y-1 text-[11px] text-[#55705a]">
                    <div className="font-semibold text-ink line-clamp-2">{selectedArticle.activeRevision?.title || selectedArticle.title}</div>
                    <div>审核状态：{selectedArticle.activeRevision?.reviewState || selectedArticle.reviewState}</div>
                    <div>最后修改：{selectedArticle.activeRevision?.lastModifiedByUsername || selectedArticle.lastModifiedBy || '—'}</div>
                  </div>
                </div>
              </div>

              {/* 结构化版本差异 */}
              <div className="space-y-2">
                <div className="flex items-center justify-between border-b border-[#e5ece1] pb-2 text-xs font-semibold text-ink">
                  <span>线上版本与待审 Revision 的结构化差异</span>
                  <span className="text-[10px] text-[#869988]">字段 / 标签 / Markdown 行</span>
                </div>
                <ArticleDiffPanel diff={articleDiff} loading={diffLoading} error={diffError} compact />
              </div>

              {/* 摘要导语 */}
              {selectedArticle.summary && (
                <div className="p-4 bg-white rounded-xl border border-[#e1ebd9] text-xs space-y-1">
                  <span className="font-bold text-forest text-[11px]">摘要自述：</span>
                  <p className="text-[#495e4d] leading-relaxed italic font-serif">
                    {selectedArticle.summary}
                  </p>
                </div>
              )}

              {/* 线上版本与待审版本正文 */}
              <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">
                <div className="space-y-2">
                  <div className="flex items-center justify-between border-b border-[#e5ece1] pb-2 text-xs font-semibold text-ink">
                    <span>当前线上正文</span>
                    <span className="text-[10px] text-[#869988] font-mono">PublishedVersion</span>
                  </div>
                  <div
                    className="article-prose bg-[#fafcf9] p-5 rounded-xl border border-[#e2e9df] text-xs leading-relaxed max-h-80 overflow-y-auto"
                    dangerouslySetInnerHTML={{ __html: selectedArticle.publishedVersion?.bodyHtml || '<p class="text-gray-400">暂无线上正文</p>' }}
                  />
                </div>
                <div className="space-y-2">
                  <div className="flex items-center justify-between border-b border-[#e5ece1] pb-2 text-xs font-semibold text-ink">
                    <span>待审 Revision 正文</span>
                    <span className="text-[10px] text-forest font-mono">Active Revision</span>
                  </div>
                  <div
                    className="article-prose bg-[#f7fbf7] p-5 rounded-xl border border-[#d9eadb] text-xs leading-relaxed max-h-80 overflow-y-auto"
                    dangerouslySetInnerHTML={{ __html: selectedArticle.activeRevision?.bodyHtml || selectedArticle.bodyHtml || '<p class="text-gray-400">正文无内容</p>' }}
                  />
                </div>
              </div>

              {/* 历史审核留痕时间线 */}
              {reviewRecords.length > 0 && (
                <div className="space-y-2 pt-2">
                  <div className="flex items-center gap-1.5 text-xs font-bold text-ink">
                    <History className="w-4 h-4 text-forest" />
                    <span>历史审核留痕 (只增不改)</span>
                  </div>
                  <div className="space-y-2 pl-2 border-l-2 border-[#d8e3d4]">
                    {reviewRecords.map(rec => (
                      <div key={rec.id} className="text-xs space-y-0.5 bg-[#f9faf7] p-2.5 rounded-lg border border-[#e5ebe0]">
                        <div className="flex items-center justify-between">
                          <span className="font-semibold text-ink">
                            结论: <strong className={rec.conclusion === 'APPROVE' ? 'text-forest' : 'text-red-700'}>{rec.conclusion}</strong>
                          </span>
                          <span className="text-[10px] text-[#8ea090]">
                            {new Date(rec.reviewedAt).toLocaleString()}
                          </span>
                        </div>
                        <div className="text-[11px] text-[#6d8270]">
                          审核人: {rec.reviewerUsername}
                          {rec.revisionVersion != null ? ` · Revision v${rec.revisionVersion}` : ''}
                          {rec.publicationType ? ` · ${rec.publicationType === 'INITIAL_PUBLICATION' ? '首次发布' : rec.publicationType === 'CONTENT_UPDATE' ? '线上内容更新' : '重新发布'}` : ''}
                        </div>
                        {rec.reason && (
                          <div className="text-[11px] text-[#8f4747] font-medium">
                            打回理由: {rec.reason}
                          </div>
                        )}
                        {rec.submissionNote && (
                          <div className="text-[11px] text-[#718774]">
                            提交说明: {rec.submissionNote}
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* 裁决表单与底部操作栏 */}
            <form onSubmit={handleExecuteDecision} className="p-5 border-t border-[#e2e9df] bg-[#f8faf6] space-y-4">
              <div className="flex items-center gap-6 text-xs font-semibold">
                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="radio"
                    name="decision"
                    value="APPROVE"
                    checked={decision === 'APPROVE'}
                    onChange={() => setDecision('APPROVE')}
                    className="accent-forest"
                  />
                  <span className="text-forest-dark">认可通过 (Approve)</span>
                </label>

                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="radio"
                    name="decision"
                    value="REJECT"
                    checked={decision === 'REJECT'}
                    onChange={() => setDecision('REJECT')}
                    className="accent-red-600"
                  />
                  <span className="text-red-700">打回修改 (Reject)</span>
                </label>
              </div>

              {/* 通过时的排期选项 */}
              {decision === 'APPROVE' ? (
                <div className="p-3.5 bg-white rounded-xl border border-[#dee8da] space-y-2 text-xs">
                  <div className="flex items-center gap-4">
                    <label className="flex items-center gap-1.5 cursor-pointer">
                      <input
                        type="radio"
                        name="schedule"
                        value="NOW"
                        checked={scheduleMode === 'NOW'}
                        onChange={() => setScheduleMode('NOW')}
                        className="accent-forest"
                      />
                      <span>立即发布上线</span>
                    </label>

                    <label className="flex items-center gap-1.5 cursor-pointer">
                      <input
                        type="radio"
                        name="schedule"
                        value="SCHEDULED"
                        checked={scheduleMode === 'SCHEDULED'}
                        onChange={() => setScheduleMode('SCHEDULED')}
                        className="accent-forest"
                      />
                      <span>预约未来发布</span>
                    </label>
                  </div>

                  {scheduleMode === 'SCHEDULED' && (
                    <div className="pt-2 flex items-center gap-2">
                      <Calendar className="w-4 h-4 text-forest" />
                      <input
                        type="datetime-local"
                        required
                        value={publishAtDate}
                        onChange={e => setPublishAtDate(e.target.value)}
                        className="px-3 py-1.5 rounded-lg border border-[#d6e0d3] text-xs outline-none"
                      />
                      <span className="text-[10px] text-[#869988]">
                        合法区间: 当前 +2分钟 至 +90天内
                      </span>
                    </div>
                  )}
                </div>
              ) : (
                /* 打回时的理由输入 */
                <div>
                  <label className="block text-xs font-semibold text-red-800 mb-1">
                    打回理由 (必填，将通知作者) <span className="text-red-500">*</span>
                  </label>
                  <textarea
                    rows={2}
                    required
                    placeholder="请详细说明打回原因与修改建议..."
                    value={rejectReason}
                    onChange={e => setRejectReason(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl border border-red-200 bg-white text-xs text-ink outline-none focus:border-red-400"
                  />
                </div>
              )}

              <div className="flex items-center justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setSelectedArticle(null)}
                  className="px-4 py-2 rounded-xl border border-[#d6e0d3] bg-white text-xs font-semibold text-[#5a715d]"
                >
                  取消
                </button>

                <button
                  type="submit"
                  disabled={submitting || Boolean(isSelfAudit)}
                  className={`px-6 py-2 rounded-xl text-xs font-bold text-white shadow transition-colors disabled:opacity-40 disabled:cursor-not-allowed ${
                    decision === 'APPROVE'
                      ? 'bg-forest hover:bg-forest-dark'
                      : 'bg-red-700 hover:bg-red-800'
                  }`}
                >
                  {submitting
                    ? '处理中...'
                    : decision === 'APPROVE'
                    ? scheduleMode === 'SCHEDULED'
                      ? '确认预约发布'
                      : '确认认可并立即发布'
                    : '确认打回稿件'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

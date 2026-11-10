import React, { useEffect, useState, useCallback } from 'react';
import { useAuth } from '../context/AuthContext';
import { adminApi } from '../api/client';
import { PlatformSite } from '../api/types';
import { ToastContainer, ToastMessage } from '../components/Toast';
import { Globe2, Plus, ExternalLink } from 'lucide-react';

export const PlatformSitesPage: React.FC = () => {
  const { isSuperAdmin } = useAuth();
  const [sites, setSites] = useState<PlatformSite[]>([]);
  const [loading, setLoading] = useState(true);

  // 新建站点弹窗
  const [modalOpen, setModalOpen] = useState(false);
  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), 4000);
  };

  const fetchSites = useCallback(() => {
    setLoading(true);
    adminApi
      .getSites()
      .then(res => {
        setSites(res);
        setLoading(false);
      })
      .catch(err => {
        addToast('error', (err as Error).message || '加载站点失败');
        setLoading(false);
      });
  }, []);

  useEffect(() => {
    fetchSites();
  }, [fetchSites]);

  const handleCreateSite = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!code.trim() || !name.trim()) return;
    setSubmitting(true);
    try {
      await adminApi.createSite({ code: code.trim(), name: name.trim() });
      addToast('success', `新站点 [${code}] 创建成功！`);
      setModalOpen(false);
      setCode('');
      setName('');
      fetchSites();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '创建站点失败');
    } finally {
      setSubmitting(false);
    }
  };

  const handleToggleSite = async (site: PlatformSite) => {
    const nextState = !site.enabled;
    const actionDesc = nextState ? '启用' : '停用';
    if (!window.confirm(`确定要${actionDesc}站点 [${site.code}] 吗？停用后该站点全部公开前台接口将整体下线，数据保留。`)) return;

    try {
      await adminApi.toggleSite(site.code, nextState);
      addToast('success', `站点 [${site.code}] 已${actionDesc}`);
      fetchSites();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '操作失败');
    }
  };

  if (!isSuperAdmin) {
    return <div className="p-8 text-center text-xs text-red-600">无权访问：仅平台超级管理员可执行站点治理。</div>;
  }

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={id => setToasts(t => t.filter(x => x.id !== id))} />

      {/* 头部 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Platform Governance / 平台级站点治理
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            多站点治理中心
          </h1>
          <p className="text-xs text-[#718573] mt-1">
            创建新站点只需站点标识与名称；站点不做物理删除，仅支持启停开关。
          </p>
        </div>

        <button
          type="button"
          onClick={() => setModalOpen(true)}
          className="inline-flex items-center gap-1.5 bg-forest hover:bg-forest-dark text-white px-4 py-2.5 rounded-xl text-xs font-semibold shadow transition-colors"
        >
          <Plus className="w-4 h-4" />
          <span>创建新站点</span>
        </button>
      </div>

      {/* 站点表格 */}
      <div className="bg-white rounded-2xl border border-[#e1e9db] overflow-hidden shadow-sm">
        {loading ? (
          <div className="py-20 text-center text-xs text-[#738875]">正在加载站点列表...</div>
        ) : (
          <table className="w-full text-left text-xs text-ink">
            <thead className="bg-[#f7f9f5] border-b border-[#e5ece2] text-[#6e8271] font-semibold">
              <tr>
                <th className="py-3 px-4">站点名称</th>
                <th className="py-3 px-4">站点标识码 (SiteCode)</th>
                <th className="py-3 px-4">运行状态</th>
                <th className="py-3 px-4">创建时间</th>
                <th className="py-3 px-4 text-right">操作</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#edf2ea]">
              {sites.map(site => (
                <tr key={site.code} className="hover:bg-[#fafbf9]">
                  <td className="py-3.5 px-4 font-bold text-ink flex items-center gap-2">
                    <Globe2 className="w-4 h-4 text-forest" />
                    <span>{site.name}</span>
                  </td>
                  <td className="py-3.5 px-4 font-mono text-[#5b7360] font-semibold">
                    {site.code}
                  </td>
                  <td className="py-3.5 px-4">
                    {site.enabled ? (
                      <span className="text-[10px] text-forest font-bold bg-[#edf5ec] px-2 py-0.5 rounded-full">
                        ● 正常运行中
                      </span>
                    ) : (
                      <span className="text-[10px] text-red-700 font-bold bg-red-50 px-2 py-0.5 rounded-full">
                        ✕ 已停用下线
                      </span>
                    )}
                  </td>
                  <td className="py-3.5 px-4 text-[#8ea090]">
                    {new Date(site.createdAt).toLocaleString()}
                  </td>
                  <td className="py-3.5 px-4 text-right space-x-3">
                    <a
                      href={`http://localhost:5173/?site=${encodeURIComponent(site.code)}`}
                      target="_blank"
                      rel="noreferrer"
                      className="text-forest hover:underline font-semibold inline-flex items-center gap-0.5"
                    >
                      <span>前台</span>
                      <ExternalLink className="w-3 h-3" />
                    </a>
                    <button
                      type="button"
                      onClick={() => handleToggleSite(site)}
                      className={`font-semibold hover:underline ${
                        site.enabled ? 'text-red-700' : 'text-forest'
                      }`}
                    >
                      {site.enabled ? '停用站点' : '恢复启用'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* 新建站点弹窗 */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
          <div className="bg-white rounded-2xl shadow-xl max-w-sm w-full p-6 border border-[#dce5d8] space-y-4 text-xs">
            <h3 className="font-bold text-sm text-ink font-serif">创建新站点</h3>
            <p className="text-[11px] text-[#718573]">只需填写站点标识与名称即可先占地盘，配置项可稍后在站点设置中补充。</p>
            <form onSubmit={handleCreateSite} className="space-y-3">
              <div>
                <label className="block font-semibold text-[#48614c] mb-1">站点标识 (全平台唯一) *</label>
                <input
                  type="text"
                  required
                  placeholder="例如: tech-insider"
                  value={code}
                  onChange={e => setCode(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none font-mono"
                />
              </div>
              <div>
                <label className="block font-semibold text-[#48614c] mb-1">站点名称 *</label>
                <input
                  type="text"
                  required
                  placeholder="例如: 科技观察周刊"
                  value={name}
                  onChange={e => setName(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none"
                />
              </div>
              <div className="flex items-center justify-end gap-2 pt-2">
                <button type="button" onClick={() => setModalOpen(false)} className="px-3 py-1.5 border rounded-lg">
                  取消
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-1.5 bg-forest text-white rounded-lg font-semibold">
                  {submitting ? '创建中...' : '确认创建'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

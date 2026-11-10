import React, { useEffect, useState, useCallback } from 'react';
import { useAuth } from '../context/AuthContext';
import { adminApi } from '../api/client';
import { SiteMemberItem, StaffAccountItem } from '../api/types';
import { ToastContainer, ToastMessage } from '../components/Toast';
import { UserPlus } from 'lucide-react';

export const SiteMembersPage: React.FC = () => {
  const { currentSite, isSuperAdmin } = useAuth();

  const [members, setMembers] = useState<SiteMemberItem[]>([]);
  const [allStaff, setAllStaff] = useState<StaffAccountItem[]>([]);
  const [loading, setLoading] = useState(true);

  // 添加成员弹窗
  const [addModal, setAddModal] = useState(false);
  const [selectedStaffId, setSelectedStaffId] = useState<number | undefined>(undefined);
  const [selectedRole, setSelectedRole] = useState<'EDITOR' | 'AUDITOR' | 'ADMIN'>('EDITOR');
  const [submitting, setSubmitting] = useState(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), 4000);
  };

  const fetchMembers = useCallback(() => {
    setLoading(true);
    adminApi
      .getSiteMembers(currentSite)
      .then(res => {
        setMembers(res);
        setLoading(false);
      })
      .catch(err => {
        addToast('error', (err as Error).message || '加载成员失败');
        setLoading(false);
      });
  }, [currentSite]);

  useEffect(() => {
    fetchMembers();
    if (isSuperAdmin) {
      adminApi.getStaffAccounts().then(setAllStaff).catch(() => {});
    }
  }, [fetchMembers, isSuperAdmin]);

  const handleAddMember = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedStaffId) return;

    setSubmitting(true);
    try {
      await adminApi.addSiteMember(currentSite, {
        staffAccountId: selectedStaffId,
        role: selectedRole,
      });
      addToast('success', '已将成员纳入本站并授予指定角色！');
      setAddModal(false);
      fetchMembers();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '添加成员失败');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRemoveMember = async (m: SiteMemberItem) => {
    if (!window.confirm(`确定要将 ${m.username} 移出本站吗？`)) return;
    try {
      await adminApi.removeSiteMember(currentSite, m.staffAccountId);
      addToast('success', `已移出成员 ${m.username}`);
      fetchMembers();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '移出成员失败');
    }
  };

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={id => setToasts(t => t.filter(x => x.id !== id))} />

      {/* 头部 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Site Governance / 成员与角色授权
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            本站成员与权限
          </h1>
          <p className="text-xs text-[#718573] mt-1">
            管理具有本站访问权的人员。后台账号是全局的，同一个人可在不同站点担任不同角色。
          </p>
        </div>

        {isSuperAdmin && (
          <button
            type="button"
            onClick={() => {
              setSelectedStaffId(undefined);
              setSelectedRole('EDITOR');
              setAddModal(true);
            }}
            className="inline-flex items-center gap-1.5 bg-forest hover:bg-forest-dark text-white px-4 py-2.5 rounded-xl text-xs font-semibold shadow transition-colors"
          >
            <UserPlus className="w-4 h-4" />
            <span>分配新成员</span>
          </button>
        )}
      </div>

      {/* 成员表格 */}
      <div className="bg-white rounded-2xl border border-[#e1e9db] overflow-hidden shadow-sm">
        {loading ? (
          <div className="py-20 text-center text-xs text-[#738875]">正在加载成员列表...</div>
        ) : members.length === 0 ? (
          <div className="py-20 text-center text-xs text-[#718573]">当前站点暂无成员配置。</div>
        ) : (
          <table className="w-full text-left text-xs text-ink">
            <thead className="bg-[#f7f9f5] border-b border-[#e5ece2] text-[#6e8271] font-semibold">
              <tr>
                <th className="py-3 px-4">员工用户名</th>
                <th className="py-3 px-4">在本站的角色</th>
                <th className="py-3 px-4">加入时间</th>
                <th className="py-3 px-4 text-right">操作</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#edf2ea]">
              {members.map(m => (
                <tr key={m.staffAccountId} className="hover:bg-[#fafbf9]">
                  <td className="py-3.5 px-4 font-bold text-ink font-mono">
                    {m.username}
                  </td>
                  <td className="py-3.5 px-4">
                    <span
                      className={`inline-flex items-center text-[10px] font-bold px-2 py-0.5 rounded-full border ${
                        m.role === 'ADMIN'
                          ? 'bg-amber-50 text-amber-800 border-amber-200'
                          : m.role === 'AUDITOR'
                          ? 'bg-blue-50 text-blue-800 border-blue-200'
                          : 'bg-[#edf5ec] text-forest border-[#d4e6cf]'
                      }`}
                    >
                      {m.role === 'ADMIN'
                        ? '站点管理员 (ADMIN)'
                        : m.role === 'AUDITOR'
                        ? '审核专员 (AUDITOR)'
                        : '内容创作者 (EDITOR)'}
                    </span>
                  </td>
                  <td className="py-3.5 px-4 text-[#8ea090]">
                    {new Date(m.joinedAt).toLocaleString()}
                  </td>
                  <td className="py-3.5 px-4 text-right">
                    {isSuperAdmin && (
                      <button
                        type="button"
                        onClick={() => handleRemoveMember(m)}
                        className="text-red-600 hover:underline font-semibold"
                      >
                        移出本站
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* 纳入新成员弹窗 (SUPER_ADMIN 独占权限) */}
      {addModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
          <div className="bg-white rounded-2xl shadow-xl max-w-sm w-full p-6 border border-[#dce5d8] space-y-4 text-xs">
            <h3 className="font-bold text-sm text-ink font-serif">为本站添加成员</h3>
            <form onSubmit={handleAddMember} className="space-y-3">
              <div>
                <label className="block font-semibold text-[#48614c] mb-1">选择全局账号</label>
                <select
                  required
                  value={selectedStaffId || ''}
                  onChange={e => setSelectedStaffId(parseInt(e.target.value, 10))}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none"
                >
                  <option value="">-- 请选择账号 --</option>
                  {allStaff.map(s => (
                    <option key={s.id} value={s.id}>
                      {s.username} {s.enabled ? '' : '(已停用)'}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block font-semibold text-[#48614c] mb-1">授予本站角色</label>
                <select
                  value={selectedRole}
                  onChange={e => setSelectedRole(e.target.value as 'EDITOR' | 'AUDITOR' | 'ADMIN')}
                  className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] outline-none"
                >
                  <option value="EDITOR">EDITOR (内容创作与草稿)</option>
                  <option value="AUDITOR">AUDITOR (内容审校与发布)</option>
                  <option value="ADMIN">ADMIN (站点配置与栏目治理)</option>
                </select>
              </div>

              <div className="flex items-center justify-end gap-2 pt-2">
                <button type="button" onClick={() => setAddModal(false)} className="px-3 py-1.5 border rounded-lg">
                  取消
                </button>
                <button
                  type="submit"
                  disabled={submitting || !selectedStaffId}
                  className="px-4 py-1.5 bg-forest text-white rounded-lg font-semibold disabled:opacity-50"
                >
                  确认分配
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

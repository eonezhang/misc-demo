import React, { useState, useEffect } from 'react';
import { adminApi } from '../api/client';
import { StaffAccountItem } from '../api/types';
import { ToastContainer, ToastMessage } from '../components/Toast';
import {
  Users,
  UserPlus,
  KeyRound,
  Search,
  CheckCircle2,
  XCircle,
  RefreshCw,
  X,
} from 'lucide-react';

export const PlatformStaffPage: React.FC = () => {
  const [staffList, setStaffList] = useState<StaffAccountItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [filterQuery, setFilterQuery] = useState('');

  // Modals
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [newUsername, setNewUsername] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [savingNew, setSavingNew] = useState(false);

  const [passwordModalOpen, setPasswordModalOpen] = useState(false);
  const [selectedStaff, setSelectedStaff] = useState<StaffAccountItem | null>(null);
  const [resetPassword, setResetPassword] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);

  // Toast
  const [toasts, setToasts] = useState<ToastMessage[]>([]);
  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => {
      setToasts(prev => prev.filter(t => t.id !== id));
    }, 4000);
  };
  const dismissToast = (id: string) => {
    setToasts(prev => prev.filter(t => t.id !== id));
  };

  const fetchStaff = async () => {
    setLoading(true);
    try {
      const data = await adminApi.getStaffAccounts();
      setStaffList(data);
    } catch (err: any) {
      addToast('error', err.message || '获取员工账号失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchStaff();
  }, []);

  const handleCreateStaff = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newUsername.trim() || !newPassword.trim()) {
      addToast('error', '请输入用户名和密码');
      return;
    }
    setSavingNew(true);
    try {
      await adminApi.createStaffAccount({
        username: newUsername.trim(),
        password: newPassword,
      });
      addToast('success', `员工账号 "${newUsername}" 创建成功`);
      setCreateModalOpen(false);
      setNewUsername('');
      setNewPassword('');
      fetchStaff();
    } catch (err: any) {
      addToast('error', err.message || '创建账号失败');
    } finally {
      setSavingNew(false);
    }
  };

  const handleToggleEnabled = async (staff: StaffAccountItem) => {
    const actionDesc = staff.enabled ? '禁用' : '启用';
    if (!confirm(`确定要${actionDesc}员工账号 "${staff.username}" 吗？`)) {
      return;
    }
    try {
      await adminApi.updateStaffAccount(staff.id, { enabled: !staff.enabled });
      addToast('success', `已${actionDesc}账号 "${staff.username}"`);
      fetchStaff();
    } catch (err: any) {
      addToast('error', err.message || `${actionDesc}账号失败`);
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedStaff || !resetPassword.trim()) {
      addToast('error', '请输入新密码');
      return;
    }
    setSavingPassword(true);
    try {
      await adminApi.updateStaffAccount(selectedStaff.id, { password: resetPassword.trim() });
      addToast('success', `员工 "${selectedStaff.username}" 密码重置成功`);
      setPasswordModalOpen(false);
      setSelectedStaff(null);
      setResetPassword('');
    } catch (err: any) {
      addToast('error', err.message || '重置密码失败');
    } finally {
      setSavingPassword(false);
    }
  };

  const filteredStaff = staffList.filter((s) =>
    s.username.toLowerCase().includes(filterQuery.toLowerCase())
  );

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={dismissToast} />

      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <Users className="w-6 h-6 text-indigo-600" />
            平台员工账号治理
          </h1>
          <p className="text-sm text-gray-500 mt-1">
            全平台统一员工认证主体库，跨站点授权前需在此注册。
          </p>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={fetchStaff}
            className="p-2 border border-gray-200 rounded-lg text-gray-600 hover:bg-gray-50"
            title="刷新"
          >
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          </button>
          <button
            onClick={() => setCreateModalOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-medium hover:bg-indigo-700 shadow-sm"
          >
            <UserPlus className="w-4 h-4" />
            创建员工账号
          </button>
        </div>
      </div>

      {/* Filter bar */}
      <div className="bg-white p-4 rounded-xl border border-gray-200 shadow-sm flex items-center justify-between gap-4">
        <div className="relative flex-1 max-w-sm">
          <Search className="w-4 h-4 absolute left-3 top-3 text-gray-400" />
          <input
            type="text"
            placeholder="搜索用户名..."
            value={filterQuery}
            onChange={(e) => setFilterQuery(e.target.value)}
            className="w-full pl-9 pr-4 py-2 text-sm border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>
        <div className="text-xs text-gray-500 font-mono">
          共 {staffList.length} 位员工
        </div>
      </div>

      {/* Staff Table */}
      <div className="bg-white rounded-xl border border-gray-200 shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-gray-400">
            <RefreshCw className="w-8 h-8 animate-spin mx-auto mb-2 text-indigo-500" />
            加载员工列表中...
          </div>
        ) : filteredStaff.length === 0 ? (
          <div className="p-12 text-center text-gray-400">
            <Users className="w-12 h-12 mx-auto mb-2 text-gray-300" />
            未找到匹配的员工账号
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-gray-50 text-gray-600 font-medium border-b border-gray-200">
                <tr>
                  <th className="py-3 px-4">ID</th>
                  <th className="py-3 px-4">用户名</th>
                  <th className="py-3 px-4">状态</th>
                  <th className="py-3 px-4">创建时间</th>
                  <th className="py-3 px-4 text-right">操作</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filteredStaff.map((staff) => (
                  <tr key={staff.id} className="hover:bg-gray-50/80 transition-colors">
                    <td className="py-3 px-4 text-gray-500 font-mono">{staff.id}</td>
                    <td className="py-3 px-4">
                      <div className="font-semibold text-gray-900 flex items-center gap-2">
                        <div className="w-7 h-7 rounded-full bg-indigo-100 text-indigo-700 flex items-center justify-center text-xs font-bold">
                          {staff.username.slice(0, 2).toUpperCase()}
                        </div>
                        {staff.username}
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      {staff.enabled ? (
                        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium bg-emerald-50 text-emerald-700 border border-emerald-200">
                          <CheckCircle2 className="w-3.5 h-3.5" />
                          正常
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium bg-red-50 text-red-700 border border-red-200">
                          <XCircle className="w-3.5 h-3.5" />
                          已停用
                        </span>
                      )}
                    </td>
                    <td className="py-3 px-4 text-gray-500 text-xs font-mono">
                      {new Date(staff.createdAt).toLocaleString()}
                    </td>
                    <td className="py-3 px-4 text-right">
                      <div className="flex items-center justify-end gap-2">
                        <button
                          onClick={() => {
                            setSelectedStaff(staff);
                            setPasswordModalOpen(true);
                          }}
                          className="px-2.5 py-1 text-xs font-medium border border-gray-200 text-gray-700 rounded-md hover:bg-gray-100 flex items-center gap-1"
                          title="重置密码"
                        >
                          <KeyRound className="w-3.5 h-3.5" />
                          重置密码
                        </button>
                        <button
                          onClick={() => handleToggleEnabled(staff)}
                          className={`px-2.5 py-1 text-xs font-medium border rounded-md ${
                            staff.enabled
                              ? 'border-red-200 text-red-600 hover:bg-red-50'
                              : 'border-emerald-200 text-emerald-600 hover:bg-emerald-50'
                          }`}
                        >
                          {staff.enabled ? '停用' : '启用'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Create Staff Modal */}
      {createModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl shadow-xl w-full max-w-md overflow-hidden animate-in fade-in zoom-in-95 duration-150">
            <div className="flex items-center justify-between px-6 py-4 border-b border-gray-200 bg-gray-50">
              <h3 className="font-bold text-gray-900 flex items-center gap-2">
                <UserPlus className="w-5 h-5 text-indigo-600" />
                创建新员工账号
              </h3>
              <button
                onClick={() => setCreateModalOpen(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleCreateStaff} className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-medium text-gray-700 mb-1">
                  登录用户名 <span className="text-red-500">*</span>
                </label>
                <input
                  type="text"
                  required
                  placeholder="例如: staff_zhang"
                  value={newUsername}
                  onChange={(e) => setNewUsername(e.target.value)}
                  className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-gray-700 mb-1">
                  初始密码 <span className="text-red-500">*</span>
                </label>
                <input
                  type="password"
                  required
                  placeholder="请输入至少6位初始密码"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                />
              </div>
              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setCreateModalOpen(false)}
                  className="px-4 py-2 border border-gray-300 rounded-lg text-sm font-medium text-gray-700 hover:bg-gray-50"
                >
                  取消
                </button>
                <button
                  type="submit"
                  disabled={savingNew}
                  className="px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-medium hover:bg-indigo-700 disabled:opacity-50"
                >
                  {savingNew ? '创建中...' : '确认创建'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Reset Password Modal */}
      {passwordModalOpen && selectedStaff && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl shadow-xl w-full max-w-md overflow-hidden animate-in fade-in zoom-in-95 duration-150">
            <div className="flex items-center justify-between px-6 py-4 border-b border-gray-200 bg-gray-50">
              <h3 className="font-bold text-gray-900 flex items-center gap-2">
                <KeyRound className="w-5 h-5 text-amber-600" />
                重置密码 - {selectedStaff.username}
              </h3>
              <button
                onClick={() => setPasswordModalOpen(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleResetPassword} className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-medium text-gray-700 mb-1">
                  新密码 <span className="text-red-500">*</span>
                </label>
                <input
                  type="password"
                  required
                  placeholder="请输入新密码"
                  value={resetPassword}
                  onChange={(e) => setResetPassword(e.target.value)}
                  className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                />
              </div>
              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setPasswordModalOpen(false)}
                  className="px-4 py-2 border border-gray-300 rounded-lg text-sm font-medium text-gray-700 hover:bg-gray-50"
                >
                  取消
                </button>
                <button
                  type="submit"
                  disabled={savingPassword}
                  className="px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-medium hover:bg-indigo-700 disabled:opacity-50"
                >
                  {savingPassword ? '保存中...' : '确认重置'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

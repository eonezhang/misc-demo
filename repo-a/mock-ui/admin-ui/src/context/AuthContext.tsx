import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { adminApi, AdminApiError } from '../api/client';
import { StaffIdentity } from '../api/types';

interface AuthContextType {
  identity: StaffIdentity | null;
  loading: boolean;
  currentSite: string;
  setCurrentSite: (site: string) => void;
  roleInCurrentSite: string | null;
  permissionsInCurrentSite: string[];
  hasPermission: (perm: string) => boolean;
  isSuperAdmin: boolean;
  login: (credentials: { username: string; password: string }) => Promise<void>;
  logout: () => Promise<void>;
  refreshIdentity: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType>({
  identity: null,
  loading: true,
  currentSite: 'huatian',
  setCurrentSite: () => {},
  roleInCurrentSite: null,
  permissionsInCurrentSite: [],
  hasPermission: () => false,
  isSuperAdmin: false,
  login: async () => {},
  logout: async () => {},
  refreshIdentity: async () => {},
});

export const useAuth = () => useContext(AuthContext);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [identity, setIdentity] = useState<StaffIdentity | null>(null);
  const [loading, setLoading] = useState(true);
  const [currentSite, setCurrentSiteState] = useState<string>(() => {
    return localStorage.getItem('cms_admin_current_site') || 'huatian';
  });

  const setCurrentSite = (site: string) => {
    setCurrentSiteState(site);
    localStorage.setItem('cms_admin_current_site', site);
  };

  const refreshIdentity = useCallback(async () => {
    try {
      const me = await adminApi.getMe();
      setIdentity(me);
      const userSites = me.sites ?? me.siteMemberships ?? [];
      // 如果当前选中的站点不在成员中且不是超管，自动切换到第一个成员站点
      if (me.platformRole !== 'SUPER_ADMIN' && userSites.length > 0) {
        const hasCurrent = userSites.some(m => m.siteCode === currentSite);
        if (!hasCurrent && userSites[0]) {
          setCurrentSite(userSites[0].siteCode);
        }
      }
    } catch (err) {
      if (err instanceof AdminApiError && err.status === 401) {
        setIdentity(null);
      }
    } finally {
      setLoading(false);
    }
  }, [currentSite]);

  useEffect(() => {
    refreshIdentity();
  }, [refreshIdentity]);

  const login = async (credentials: { username: string; password: string }) => {
    await adminApi.login(credentials);
    await refreshIdentity();
  };

  const logout = async () => {
    try {
      await adminApi.logout();
    } finally {
      setIdentity(null);
    }
  };

  const isSuperAdmin = identity?.platformRole === 'SUPER_ADMIN';

  const userSites = identity?.sites ?? identity?.siteMemberships ?? [];
  const membership = userSites.find(m => m.siteCode === currentSite);
  const roleInCurrentSite = membership ? membership.role : null;
  const permissionsInCurrentSite = membership ? membership.permissions : [];

  const hasPermission = (perm: string): boolean => {
    if (isSuperAdmin) {
      // 平台超管拥有平台权限，且若有站点成员也拥有对应权限
      if (identity?.permissions?.includes(perm)) return true;
      if (permissionsInCurrentSite.includes(perm)) return true;
      // 超管在平台级治理拥有最高权限
      if (['site:create', 'site:disable', 'siteMembership:manage'].includes(perm)) return true;
    }
    return permissionsInCurrentSite.includes(perm);
  };

  return (
    <AuthContext.Provider
      value={{
        identity,
        loading,
        currentSite,
        setCurrentSite,
        roleInCurrentSite,
        permissionsInCurrentSite,
        hasPermission,
        isSuperAdmin,
        login,
        logout,
        refreshIdentity,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

import { createContext, ReactNode, useCallback, useContext, useEffect, useState } from 'react';
import { api } from '../lib/api';
import { BranchSummary, UserProfile } from '../types';

interface AuthContextValue {
  user: UserProfile | null;
  branches: BranchSummary[];
  selectedBranchId: string | null; // null means "All Branches"
  setSelectedBranchId: (id: string | null) => void;
  loading: boolean;
  refreshProfile: () => Promise<void>;
  login: (email: string, password: string) => Promise<UserProfile>;
  logout: () => Promise<void>;
  setTokensAndLoad: (accessToken: string, refreshToken: string) => Promise<void>;
  hasBranchPermission: (permissionCode: string) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [branches, setBranches] = useState<BranchSummary[]>([]);
  const [selectedBranchId, setSelectedBranchId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshProfile = useCallback(async () => {
    const token = localStorage.getItem('dm_access_token');
    if (!token) {
      setUser(null);
      setBranches([]);
      setLoading(false);
      return;
    }
    try {
      const meRes = await api.get('/auth/me');
      const profile: UserProfile = meRes.data.data;
      setUser(profile);

      if (profile.role === 'DOCTOR' || profile.role === 'BRANCH_STAFF') {
        const brRes = await api.get('/branches');
        const list: BranchSummary[] = brRes.data.data || [];
        setBranches(list);
        if (profile.role === 'BRANCH_STAFF' && list.length === 1) {
          setSelectedBranchId(list[0].id);
        }
      }
    } catch {
      localStorage.removeItem('dm_access_token');
      localStorage.removeItem('dm_refresh_token');
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshProfile();
  }, [refreshProfile]);

  const login = async (email: string, password: string) => {
    const res = await api.post('/auth/login', { email, password });
    const { accessToken, refreshToken } = res.data.data;
    localStorage.setItem('dm_access_token', accessToken);
    localStorage.setItem('dm_refresh_token', refreshToken);
    await refreshProfile();
    return res.data.data.user as UserProfile;
  };

  const setTokensAndLoad = async (accessToken: string, refreshToken: string) => {
    localStorage.setItem('dm_access_token', accessToken);
    localStorage.setItem('dm_refresh_token', refreshToken);
    setLoading(true);
    await refreshProfile();
  };

  const logout = async () => {
    const refreshToken = localStorage.getItem('dm_refresh_token');
    try {
      await api.post('/auth/logout', { refreshToken });
    } catch {
      // ignore
    }
    localStorage.removeItem('dm_access_token');
    localStorage.removeItem('dm_refresh_token');
    setUser(null);
    setBranches([]);
    setSelectedBranchId(null);
  };

  const hasBranchPermission = (permissionCode: string) => {
    if (!user) return false;
    if (user.role === 'DOCTOR') return true;
    if (user.role !== 'BRANCH_STAFF') return false;
    if (selectedBranchId) {
      return (user.branchPermissions?.[selectedBranchId] || []).includes(permissionCode);
    }
    return Object.values(user.branchPermissions || {}).some((list) => list.includes(permissionCode));
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        branches,
        selectedBranchId,
        setSelectedBranchId,
        loading,
        refreshProfile,
        login,
        logout,
        setTokensAndLoad,
        hasBranchPermission,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}

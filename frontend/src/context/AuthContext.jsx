import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/services';

const AuthContext = createContext(null);

function readStoredUser() {
  try {
    const raw = localStorage.getItem('queueflow_user');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('queueflow_token') || '');
  const [user, setUser] = useState(() => readStoredUser());
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('queueflow_token')));

  const clearSession = useCallback(() => {
    localStorage.removeItem('queueflow_token');
    localStorage.removeItem('queueflow_user');
    setToken('');
    setUser(null);
  }, []);

  const persistSession = useCallback((authData) => {
    const profile = {
      id: authData.userId,
      fullName: authData.fullName,
      email: authData.email,
      role: authData.role,
    };
    localStorage.setItem('queueflow_token', authData.token);
    localStorage.setItem('queueflow_user', JSON.stringify(profile));
    setToken(authData.token);
    setUser(profile);
    return profile;
  }, []);

  const refreshProfile = useCallback(async () => {
    if (!localStorage.getItem('queueflow_token')) {
      setLoading(false);
      return null;
    }
    try {
      const profile = await authApi.me();
      localStorage.setItem('queueflow_user', JSON.stringify(profile));
      setUser(profile);
      return profile;
    } catch {
      clearSession();
      return null;
    } finally {
      setLoading(false);
    }
  }, [clearSession]);

  useEffect(() => {
    refreshProfile();
  }, [refreshProfile]);

  useEffect(() => {
    const handleUnauth = () => clearSession();
    window.addEventListener('queueflow:unauthorized', handleUnauth);
    return () => window.removeEventListener('queueflow:unauthorized', handleUnauth);
  }, [clearSession]);

  const login = useCallback(async (email, password) => {
    const data = await authApi.login({ email, password });
    return persistSession(data);
  }, [persistSession]);

  const register = useCallback(async (payload) => {
    const data = await authApi.register(payload);
    return persistSession(data);
  }, [persistSession]);

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } catch {
      // Stateless logout cleanup even if network call fails
    }
    clearSession();
  }, [clearSession]);

  const homePathForRole = useCallback((role) => {
    if (role === 'ADMIN') return '/admin';
    if (role === 'STAFF') return '/staff';
    return '/dashboard';
  }, []);

  return (
    <AuthContext.Provider value={{
      token,
      user,
      loading,
      isAuthenticated: Boolean(token && user),
      login,
      register,
      logout,
      refreshProfile,
      homePathForRole,
    }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}

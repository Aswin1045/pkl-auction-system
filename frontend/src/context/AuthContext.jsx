import React, { createContext, useContext, useEffect, useState } from 'react';
import { AuthAPI } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem('pkl_token');
    if (!token) {
      setLoading(false);
      return;
    }
    AuthAPI.me()
      .then((u) => setUser(u))
      .catch(() => {
        localStorage.removeItem('pkl_token');
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const login = async (email, password) => {
    const res = await AuthAPI.login({ email, password });
    localStorage.setItem('pkl_token', res.token);
    setUser({
      id: res.userId,
      fullName: res.fullName,
      email: res.email,
      roles: res.roles,
      teamId: res.teamId,
      teamName: res.teamName,
    });
    return res;
  };

  const register = async (payload) => {
    const res = await AuthAPI.register(payload);
    localStorage.setItem('pkl_token', res.token);
    setUser({
      id: res.userId,
      fullName: res.fullName,
      email: res.email,
      roles: res.roles,
      teamId: res.teamId,
      teamName: res.teamName,
    });
    return res;
  };

  const logout = () => {
    localStorage.removeItem('pkl_token');
    setUser(null);
  };

  const isAdmin = Boolean(user?.roles?.includes('ROLE_ADMIN'));
  const isTeamOwner = Boolean(user?.roles?.includes('ROLE_TEAM_OWNER'));

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, isAdmin, isTeamOwner }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}


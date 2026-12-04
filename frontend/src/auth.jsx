import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import api from './api';

const AuthContext = createContext(null);

export const homePath = (role) =>
  ({ STUDENT: '/student', PARENT: '/parent', WARDEN: '/warden', GUARD: '/guard', ADMIN: '/admin' })[role] || '/login';

function readUser() {
  try {
    return JSON.parse(sessionStorage.getItem('user'));
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(readUser);

  const setAuthSession = useCallback((data) => {
    const next = { userId: data.userId, name: data.name, role: data.role };
    sessionStorage.setItem('token', data.token);
    sessionStorage.setItem('user', JSON.stringify(next));
    setUser(next);
    return next;
  }, []);

  const login = useCallback(async (emailOrRegisterNumber, password) => {
    const { data } = await api.post('/auth/login', { email: emailOrRegisterNumber, password });
    return setAuthSession(data);
  }, [setAuthSession]);

  const registerStudent = useCallback(async (payload) => {
    const { data } = await api.post('/auth/register/student', payload);
    return setAuthSession(data);
  }, [setAuthSession]);

  const registerParent = useCallback(async (payload) => {
    const { data } = await api.post('/auth/register/parent', payload);
    return setAuthSession(data);
  }, [setAuthSession]);

  const logout = useCallback(() => {
    sessionStorage.clear();
    setUser(null);
  }, []);

  const value = useMemo(
    () => ({ user, login, registerStudent, registerParent, logout }),
    [user, login, registerStudent, registerParent, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);

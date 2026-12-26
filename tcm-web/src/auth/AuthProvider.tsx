/* eslint-disable react-refresh/only-export-components */
import { useQueryClient } from '@tanstack/react-query';
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';

import { logoutTcm } from '../api/client';
import { clearSession, readSession, writeSession, type TcmSession } from './session';

interface AuthContextValue {
  session: TcmSession | null;
  signIn: (session: TcmSession) => void;
  signOut: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [session, setSession] = useState<TcmSession | null>(() => readSession());

  useEffect(() => {
    const onExpired = () => {
      setSession(null);
      queryClient.clear();
    };
    window.addEventListener('tcm-auth-expired', onExpired);
    return () => window.removeEventListener('tcm-auth-expired', onExpired);
  }, [queryClient]);

  const signIn = useCallback(
    (next: TcmSession) => {
      writeSession(next);
      queryClient.clear();
      setSession(next);
    },
    [queryClient],
  );

  const signOut = useCallback(() => {
    // 先发请求（同步读取 header），再立刻清本地状态；网络失败也允许退出。
    void logoutTcm().catch(() => undefined);
    clearSession();
    queryClient.clear();
    setSession(null);
  }, [queryClient]);

  const value = useMemo(() => ({ session, signIn, signOut }), [session, signIn, signOut]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext);
  if (!value) {
    throw new Error('useAuth 必须在 AuthProvider 内使用');
  }
  return value;
}

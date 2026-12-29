import {
  createContext,
  useCallback,
  useContext,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { QueryClientContext } from '@tanstack/react-query';
import { configureApiAuth } from '../api/client';
import { authApi } from '../api/endpoints';
import type { RolUsuario, UsuarioMe } from '../types/api';

export const SESSION_STORAGE_KEY = 'asistia_session';

interface StoredSession {
  token: string;
  usuario: UsuarioMe;
}

interface AuthContextValue {
  token: string | null;
  usuario: UsuarioMe | null;
  isAuthenticated: boolean;
  sessionExpiredNotice: string | null;
  login: (email: string, password: string) => Promise<UsuarioMe>;
  logout: (reason?: string) => void;
  clearExpiredNotice: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function defaultRouteForRole(rol: RolUsuario): string {
  switch (rol) {
    case 'EMPLEADO':
      return '/mi-marcacion';
    case 'ADMIN_SISTEMA':
      return '/auditoria';
    case 'ADMIN_RRHH':
    case 'SUPERVISOR':
      return '/panel-diario';
  }
}

function readStoredSession(): StoredSession | null {
  try {
    const raw = localStorage.getItem(SESSION_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as StoredSession;
    if (parsed?.token && parsed?.usuario?.email && parsed?.usuario?.rol) {
      return parsed;
    }
    return null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useContext(QueryClientContext);
  const [session, setSession] = useState<StoredSession | null>(() => readStoredSession());
  const [sessionExpiredNotice, setSessionExpiredNotice] = useState<string | null>(null);

  const sessionRef = useRef<StoredSession | null>(session);
  sessionRef.current = session;

  const logout = useCallback(
    (reason?: string) => {
      sessionRef.current = null;
      localStorage.removeItem(SESSION_STORAGE_KEY);
      queryClient?.clear();
      setSession(null);
      if (reason) {
        setSessionExpiredNotice(reason);
      }
    },
    [queryClient]
  );

  const logoutRef = useRef(logout);
  logoutRef.current = logout;

  // Registro síncrono antes del montaje de efectos hijos (evita race condition en F5 y post-login)
  configureApiAuth(
    () => sessionRef.current?.token ?? null,
    () => logoutRef.current('Tu sesión ha expirado o la cuenta fue desactivada. Inicia sesión nuevamente.')
  );

  const login = useCallback(
    async (email: string, password: string): Promise<UsuarioMe> => {
      const res = await authApi.login(email.trim(), password);
      const next: StoredSession = { token: res.accessToken, usuario: res.usuario };
      sessionRef.current = next;
      localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(next));
      queryClient?.clear();
      setSession(next);
      setSessionExpiredNotice(null);
      return res.usuario;
    },
    [queryClient]
  );

  const clearExpiredNotice = useCallback(() => setSessionExpiredNotice(null), []);

  const value = useMemo<AuthContextValue>(
    () => ({
      token: session?.token ?? null,
      usuario: session?.usuario ?? null,
      isAuthenticated: Boolean(session?.token && session?.usuario),
      sessionExpiredNotice,
      login,
      logout,
      clearExpiredNotice,
    }),
    [session, sessionExpiredNotice, login, logout, clearExpiredNotice]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth debe utilizarse dentro de AuthProvider.');
  }
  return ctx;
}

import { useEffect } from 'react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider, SESSION_STORAGE_KEY, useAuth } from '../AuthContext';
import { apiRequest } from '../../api/client';

describe('AuthProvider + apiRequest sincronización de token', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('envía Authorization Bearer en el primer efecto hijo tras recarga (F5) sin race condition', async () => {
    localStorage.setItem(
      SESSION_STORAGE_KEY,
      JSON.stringify({
        token: 'jwt-persisted-f5',
        usuario: { id: 2, email: 'rrhh@empresa.com', rol: 'ADMIN_RRHH', activo: true, ultimoAcceso: null },
      })
    );

    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    );

    function ChildMountFetcher() {
      useEffect(() => {
        void apiRequest('/api/v1/sistema/hora-oficial');
      }, []);
      return <div>Montado</div>;
    }

    const qc = new QueryClient();
    render(
      <QueryClientProvider client={qc}>
        <AuthProvider>
          <ChildMountFetcher />
        </AuthProvider>
      </QueryClientProvider>
    );

    await waitFor(() => {
      expect(fetchSpy).toHaveBeenCalledTimes(1);
    });

    const [, init] = fetchSpy.mock.calls[0];
    const headers = init?.headers as Headers;
    expect(headers.get('Authorization')).toBe('Bearer jwt-persisted-f5');
  });

  it('limpia el caché de TanStack Query al cerrar sesión para evitar fuga visual entre roles', async () => {
    const qc = new QueryClient();
    qc.setQueryData(['novedades', 'contadores'], { pendientes: 5 });

    localStorage.setItem(
      SESSION_STORAGE_KEY,
      JSON.stringify({
        token: 'jwt-rrhh',
        usuario: { id: 2, email: 'rrhh@empresa.com', rol: 'ADMIN_RRHH', activo: true, ultimoAcceso: null },
      })
    );

    function LogoutTrigger() {
      const { logout } = useAuth();
      useEffect(() => {
        logout();
      }, [logout]);
      return null;
    }

    render(
      <QueryClientProvider client={qc}>
        <AuthProvider>
          <LogoutTrigger />
        </AuthProvider>
      </QueryClientProvider>
    );

    await waitFor(() => {
      expect(qc.getQueryData(['novedades', 'contadores'])).toBeUndefined();
    });
  });
});

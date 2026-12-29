import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '../../auth/AuthContext';
import { LoginPage } from '../LoginPage';
import { authApi } from '../../api/endpoints';
import { ApiClientError } from '../../api/client';

describe('LoginPage', () => {
  it('valida campos obligatorios y muestra alerta clara ante bloqueo 423 Locked', async () => {
    const user = userEvent.setup();
    vi.spyOn(authApi, 'login').mockRejectedValueOnce(
      new ApiClientError(
        423,
        'Cuenta bloqueada temporalmente por múltiples intentos fallidos. Intenta nuevamente más tarde.'
      )
    );

    render(
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    // Envío vacío muestra validación cliente
    await user.click(screen.getByRole('button', { name: /ingresar/i }));
    expect(screen.getByText(/ingresa un correo corporativo válido/i)).toBeInTheDocument();

    // Envío con credenciales que reciben 423 Locked
    await user.type(screen.getByLabelText(/correo electrónico/i), 'empleado@empresa.com');
    await user.type(screen.getByLabelText(/^contraseña$/i), 'ClaveIncorrecta1');
    await user.click(screen.getByRole('button', { name: /ingresar/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/bloqueada temporalmente/i);
    });
  });

  it('autentica un EMPLEADO y redirige automáticamente a /mi-marcacion', async () => {
    const user = userEvent.setup();
    vi.spyOn(authApi, 'login').mockResolvedValueOnce({
      accessToken: 'jwt-token-demo',
      tokenType: 'Bearer',
      expiresInSeconds: 28800,
      usuario: {
        id: 4,
        email: 'empleado@empresa.com',
        rol: 'EMPLEADO',
        activo: true,
        ultimoAcceso: '2026-12-28T08:00:00-05:00',
      },
    });

    render(
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/mi-marcacion" element={<div>Portal Mi Marcación</div>} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText(/correo electrónico/i), 'empleado@empresa.com');
    await user.type(screen.getByLabelText(/^contraseña$/i), 'Admin123*');
    await user.click(screen.getByRole('button', { name: /ingresar/i }));

    await waitFor(() => {
      expect(screen.getByText('Portal Mi Marcación')).toBeInTheDocument();
    });
  });
});

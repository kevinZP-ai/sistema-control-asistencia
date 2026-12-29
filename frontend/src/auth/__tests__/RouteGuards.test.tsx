import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AuthProvider, SESSION_STORAGE_KEY } from '../AuthContext';
import { ProtectedRoute, RoleGuard } from '../RouteGuards';

describe('RouteGuards', () => {
  it('redirige a /login cuando no existe sesión activa', () => {
    render(
      <MemoryRouter initialEntries={['/panel-diario']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<div>Pantalla Login</div>} />
            <Route
              path="/panel-diario"
              element={
                <ProtectedRoute>
                  <div>Panel Diario Privado</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('Pantalla Login')).toBeInTheDocument();
  });

  it('impide a un EMPLEADO acceder a /auditoria redirigiéndolo a su ruta autorizada', () => {
    localStorage.setItem(
      SESSION_STORAGE_KEY,
      JSON.stringify({
        token: 'fake-jwt',
        usuario: {
          id: 4,
          email: 'empleado@empresa.com',
          rol: 'EMPLEADO',
          activo: true,
          ultimoAcceso: null,
        },
      })
    );

    render(
      <MemoryRouter initialEntries={['/auditoria']}>
        <AuthProvider>
          <Routes>
            <Route path="/mi-marcacion" element={<div>Mi Marcación Segura</div>} />
            <Route
              path="/auditoria"
              element={
                <ProtectedRoute>
                  <RoleGuard allowedRoles={['ADMIN_SISTEMA']}>
                    <div>Auditoría Secreta</div>
                  </RoleGuard>
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.queryByText('Auditoría Secreta')).not.toBeInTheDocument();
    expect(screen.getByText('Mi Marcación Segura')).toBeInTheDocument();
  });
});

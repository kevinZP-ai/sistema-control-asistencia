import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider, defaultRouteForRole, useAuth } from './auth/AuthContext';
import { ProtectedRoute, RoleGuard } from './auth/RouteGuards';
import { ToastProvider } from './hooks/useToast';
import { LoginPage } from './pages/LoginPage';
import { MiHistorialPage, MiMarcacionPage } from './pages/MiMarcacionPage';
import { PanelDiarioPage } from './pages/PanelDiarioPage';
import { OrganizacionPage } from './pages/OrganizacionPage';
import { NovedadesPage } from './pages/NovedadesPage';
import { AppShell } from './components/AppShell';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

function RootRedirect() {
  const { isAuthenticated, usuario } = useAuth();
  if (!isAuthenticated || !usuario) {
    return <Navigate to="/login" replace />;
  }
  return <Navigate to={defaultRouteForRole(usuario.rol)} replace />;
}

function PlaceholderView({ title }: { title: string }) {
  return (
    <AppShell title={title}>
      <div className="rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-600">
        Módulo listo para integración en la siguiente tarea.
      </div>
    </AppShell>
  );
}

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route
                path="/panel-diario"
                element={
                  <ProtectedRoute>
                    <RoleGuard allowedRoles={['ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR']}>
                      <PanelDiarioPage />
                    </RoleGuard>
                  </ProtectedRoute>
                }
              />
              <Route
                path="/mi-marcacion"
                element={
                  <ProtectedRoute>
                    <RoleGuard allowedRoles={['EMPLEADO', 'SUPERVISOR', 'ADMIN_RRHH']}>
                      <MiMarcacionPage />
                    </RoleGuard>
                  </ProtectedRoute>
                }
              />
              <Route
                path="/mi-historial"
                element={
                  <ProtectedRoute>
                    <RoleGuard allowedRoles={['EMPLEADO', 'SUPERVISOR', 'ADMIN_RRHH']}>
                      <MiHistorialPage />
                    </RoleGuard>
                  </ProtectedRoute>
                }
              />
              <Route
                path="/organizacion"
                element={
                  <ProtectedRoute>
                    <RoleGuard allowedRoles={['ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR']}>
                      <OrganizacionPage />
                    </RoleGuard>
                  </ProtectedRoute>
                }
              />
              <Route
                path="/novedades"
                element={
                  <ProtectedRoute>
                    <NovedadesPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/reportes"
                element={
                  <ProtectedRoute>
                    <RoleGuard allowedRoles={['ADMIN_RRHH', 'ADMIN_SISTEMA', 'SUPERVISOR']}>
                      <PlaceholderView title="Reportes de Asistencia" />
                    </RoleGuard>
                  </ProtectedRoute>
                }
              />
              <Route
                path="/auditoria"
                element={
                  <ProtectedRoute>
                    <RoleGuard allowedRoles={['ADMIN_SISTEMA']}>
                      <PlaceholderView title="Auditoría del Sistema" />
                    </RoleGuard>
                  </ProtectedRoute>
                }
              />
              <Route path="*" element={<RootRedirect />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </QueryClientProvider>
  );
}

export default App;

import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { defaultRouteForRole, useAuth } from './AuthContext';
import type { RolUsuario } from '../types/api';

export function ProtectedRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth();
  const location = useLocation();
  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  }
  return <>{children}</>;
}

export function RoleGuard({
  allowedRoles,
  children,
}: {
  allowedRoles: RolUsuario[];
  children: ReactNode;
}) {
  const { usuario } = useAuth();
  if (!usuario) {
    return <Navigate to="/login" replace />;
  }
  if (!allowedRoles.includes(usuario.rol)) {
    return <Navigate to={defaultRouteForRole(usuario.rol)} replace />;
  }
  return <>{children}</>;
}

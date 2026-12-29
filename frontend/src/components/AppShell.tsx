import { useState, type ReactNode } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  LayoutGrid,
  Fingerprint,
  History,
  Users,
  CalendarCheck,
  BarChart3,
  ShieldCheck,
  LogOut,
  Menu,
  X,
} from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { useServerClock } from '../hooks/useServerClock';
import { novedadApi } from '../api/endpoints';
import type { RolUsuario } from '../types/api';

interface AppShellProps {
  title: string;
  actions?: ReactNode;
  children: ReactNode;
}

const ROLE_LABELS: Record<RolUsuario, string> = {
  ADMIN_RRHH: 'Admin RR.HH.',
  ADMIN_SISTEMA: 'Admin TI',
  SUPERVISOR: 'Supervisor',
  EMPLEADO: 'Empleado',
};

function getInitials(email: string): string {
  const local = email.split('@')[0] ?? 'US';
  const parts = local.split(/[._-]/).filter(Boolean);
  if (parts.length >= 2) {
    return (parts[0][0] + parts[1][0]).toUpperCase();
  }
  return local.slice(0, 2).toUpperCase();
}

export function AppShell({ title, actions, children }: AppShellProps) {
  const { usuario, logout } = useAuth();
  const navigate = useNavigate();
  const clock = useServerClock(Boolean(usuario));
  const [mobileOpen, setMobileOpen] = useState(false);

  const rol = usuario?.rol ?? 'EMPLEADO';
  const isEmployeePortalOnly = rol === 'EMPLEADO';

  const { data: contadores } = useQuery({
    queryKey: ['novedades', 'contadores'],
    queryFn: novedadApi.contadores,
    enabled: Boolean(usuario),
    staleTime: 30_000,
  });

  const pendingBadge = contadores?.pendientes ?? 0;

  const navItems = [
    ...(rol !== 'EMPLEADO'
      ? [{ to: '/panel-diario', label: 'Panel Diario', icon: LayoutGrid, badge: 0 }]
      : []),
    ...(rol !== 'ADMIN_SISTEMA'
      ? [{ to: '/mi-marcacion', label: 'Mi Marcación', icon: Fingerprint, badge: 0 }]
      : []),
    ...(isEmployeePortalOnly
      ? [{ to: '/mi-historial', label: 'Mi Historial', icon: History, badge: 0 }]
      : []),
    ...(rol !== 'EMPLEADO'
      ? [{ to: '/organizacion', label: 'Empleados, Turnos y Festivos', icon: Users, badge: 0 }]
      : []),
    {
      to: '/novedades',
      label: isEmployeePortalOnly ? 'Mis Novedades' : 'Novedades',
      icon: CalendarCheck,
      badge: pendingBadge,
    },
    ...(rol !== 'EMPLEADO'
      ? [{ to: '/reportes', label: 'Reportes e IA', icon: BarChart3, badge: 0 }]
      : []),
  ];

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const sidebarContent = (
    <div className="flex h-full flex-col bg-white">
      {/* Brand */}
      <div className="flex items-center gap-3 px-5 py-5">
        <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-navy-900 text-sm font-extrabold text-white shadow-xs">
          A
        </div>
        <div className="min-w-0">
          <div className="text-sm font-extrabold tracking-tight text-slate-900">AsistIA</div>
          <div className="truncate text-[11px] font-medium text-slate-500">
            {isEmployeePortalOnly ? 'Portal Empleado' : 'Control Empresarial'}
          </div>
        </div>
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-1 px-3 py-2" aria-label="Navegación principal">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) =>
                `flex items-center justify-between gap-2.5 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-blue-50 text-navy-800 font-semibold'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`
              }
            >
              <span className="flex items-center gap-2.5 leading-snug">
                <Icon className="h-4 w-4 shrink-0" />
                <span>{item.label}</span>
              </span>
              {item.badge > 0 && (
                <span className="tabular-nums rounded-full bg-blue-100 px-2 py-0.5 text-[11px] font-bold text-navy-800">
                  {item.badge}
                </span>
              )}
            </NavLink>
          );
        })}
      </nav>

      {/* Bottom section */}
      <div className="space-y-1 border-t border-slate-200 px-3 py-3">
        {rol === 'ADMIN_SISTEMA' && (
          <NavLink
            to="/auditoria"
            onClick={() => setMobileOpen(false)}
            className={({ isActive }) =>
              `flex items-center gap-2.5 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors ${
                isActive
                  ? 'bg-blue-50 text-navy-800 font-semibold'
                  : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
              }`
            }
          >
            <ShieldCheck className="h-4 w-4 shrink-0" />
            <span>Auditoría del Sistema</span>
          </NavLink>
        )}
        <button
          type="button"
          onClick={handleLogout}
          className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2.5 text-sm font-medium text-slate-600 transition-colors hover:bg-red-50 hover:text-red-700"
        >
          <LogOut className="h-4 w-4 shrink-0" />
          <span>Cerrar sesión</span>
        </button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-slate-50">
      {/* Desktop Sidebar */}
      <aside className="hidden w-60 shrink-0 border-r border-slate-200 bg-white lg:block">
        <div className="sticky top-0 h-screen">{sidebarContent}</div>
      </aside>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="relative w-64 max-w-[80vw] border-r border-slate-200 bg-white shadow-xl">
            <button
              type="button"
              onClick={() => setMobileOpen(false)}
              aria-label="Cerrar menú"
              className="absolute top-4 right-3 rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"
            >
              <X className="h-5 w-5" />
            </button>
            {sidebarContent}
          </div>
          <button
            type="button"
            aria-label="Cerrar fondo de menú"
            className="flex-1 bg-slate-900/40"
            onClick={() => setMobileOpen(false)}
          />
        </div>
      )}

      {/* Main Content */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur-xs">
          <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-3.5 sm:px-6 lg:px-8">
            <div className="flex items-center gap-3">
              <button
                type="button"
                onClick={() => setMobileOpen(true)}
                aria-label="Abrir menú"
                className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
              >
                <Menu className="h-5 w-5" />
              </button>
              <div>
                <h1 className="text-lg font-extrabold tracking-tight text-slate-900 sm:text-xl">
                  {title}
                </h1>
                <div className="mt-0.5 flex items-center gap-1.5 text-xs text-slate-500">
                  <span className="h-2 w-2 rounded-full bg-emerald-500" aria-hidden="true" />
                  <span className="tabular-nums font-medium">
                    {clock.formattedDate} · {clock.formattedTime} · Hora oficial
                  </span>
                </div>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-3">
              {actions}
              {usuario && (
                <div className="flex items-center gap-2.5 border-l border-slate-200 pl-3">
                  <div className="flex h-9 w-9 items-center justify-center rounded-full bg-navy-900 text-xs font-bold text-white">
                    {getInitials(usuario.email)}
                  </div>
                  <div className="hidden text-left sm:block">
                    <div className="max-w-[170px] truncate text-xs font-bold text-slate-900">
                      {usuario.email}
                    </div>
                    <div className="text-[11px] font-medium text-slate-500">
                      {ROLE_LABELS[usuario.rol]}
                    </div>
                  </div>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="flex-1 px-4 py-6 sm:px-6 lg:px-8">
          <div className="mx-auto max-w-[1380px]">{children}</div>
        </main>
      </div>
    </div>
  );
}

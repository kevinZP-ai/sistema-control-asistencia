import { useState, type FormEvent } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { Clock, CalendarCheck, Sparkles, Eye, EyeOff, Shield, AlertCircle } from 'lucide-react';
import { defaultRouteForRole, useAuth } from '../auth/AuthContext';
import { ApiClientError } from '../api/client';

export function LoginPage() {
  const { isAuthenticated, usuario, login, sessionExpiredNotice, clearExpiredNotice } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [fieldError, setFieldError] = useState<{ email?: string; password?: string }>({});

  if (isAuthenticated && usuario) {
    return <Navigate to={defaultRouteForRole(usuario.rol)} replace />;
  }

  const todayFormatted = new Intl.DateTimeFormat('es-CO', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date());

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    clearExpiredNotice();
    setErrorMsg(null);

    const nextFieldErrors: { email?: string; password?: string } = {};
    if (!email.trim() || !email.includes('@')) {
      nextFieldErrors.email = 'Ingresa un correo corporativo válido.';
    }
    if (!password) {
      nextFieldErrors.password = 'Ingresa tu contraseña.';
    }
    setFieldError(nextFieldErrors);
    if (Object.keys(nextFieldErrors).length > 0) {
      return;
    }

    setSubmitting(true);
    try {
      const me = await login(email, password);
      navigate(defaultRouteForRole(me.rol), { replace: true });
    } catch (err) {
      if (err instanceof ApiClientError) {
        setErrorMsg(err.message);
      } else {
        setErrorMsg('No se pudo conectar con el servidor de autenticación.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="grid min-h-screen lg:grid-cols-[1.15fr_1fr]">
      {/* Panel izquierdo corporativo fiel a 01-inicio-sesion.png */}
      <section className="login-grid-bg relative hidden flex-col justify-between overflow-hidden px-12 py-10 text-white lg:flex">
        <div
          className="pointer-events-none absolute -top-24 -right-24 h-[420px] w-[420px] rounded-full border border-white/10"
          aria-hidden="true"
        />
        <div
          className="pointer-events-none absolute -top-8 -right-8 h-[300px] w-[300px] rounded-full border border-white/10"
          aria-hidden="true"
        />

        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-white text-base font-extrabold text-navy-900 shadow-sm">
            A
          </div>
          <div>
            <div className="text-base font-extrabold tracking-tight">AsistIA</div>
            <div className="text-xs text-blue-100/80">Control Empresarial</div>
          </div>
        </div>

        <div className="max-w-lg">
          <h1 className="text-3xl leading-tight font-extrabold tracking-tight text-white xl:text-4xl">
            Control de asistencia confiable, transparente y potenciado con IA
          </h1>

          <ul className="mt-8 space-y-4 text-sm font-medium text-blue-50">
            <li className="flex items-center gap-3.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-full bg-blue-500/30 text-blue-100">
                <Clock className="h-4 w-4" />
              </span>
              Fecha y hora exacta del servidor (cero tolerancia)
            </li>
            <li className="flex items-center gap-3.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-full bg-blue-500/30 text-blue-100">
                <CalendarCheck className="h-4 w-4" />
              </span>
              Novedades, soportes y festivos trazables
            </li>
            <li className="flex items-center gap-3.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-full bg-blue-500/30 text-blue-100">
                <Sparkles className="h-4 w-4" />
              </span>
              Reportes ejecutivos con IA local de solo lectura
            </li>
          </ul>
        </div>

        <div className="flex items-center justify-between border-t border-white/15 pt-5 text-xs text-blue-100/80">
          <span>Sincronización horaria oficial</span>
          <span className="tabular-nums font-semibold text-white">{todayFormatted}</span>
        </div>
      </section>

      {/* Panel derecho de inicio de sesión */}
      <section className="flex flex-col items-center justify-center bg-white px-6 py-12 sm:px-12">
        <div className="w-full max-w-md">
          <div className="mb-8 flex items-center gap-3 lg:hidden">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-navy-900 text-base font-extrabold text-white">
              A
            </div>
            <div>
              <div className="text-base font-extrabold text-slate-900">AsistIA</div>
              <div className="text-xs text-slate-500">Control Empresarial</div>
            </div>
          </div>

          <h2 className="text-2xl font-extrabold tracking-tight text-slate-900">Iniciar sesión</h2>
          <p className="mt-1.5 text-sm text-slate-500">Ingresa con tu correo corporativo</p>

          {(errorMsg || sessionExpiredNotice) && (
            <div
              role="alert"
              className="mt-5 flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-xs font-medium text-red-800"
            >
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
              <span>{errorMsg || sessionExpiredNotice}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate className="mt-6 space-y-4">
            <div>
              <label htmlFor="login-email" className="block text-xs font-semibold text-slate-700">
                Correo electrónico
              </label>
              <input
                id="login-email"
                type="email"
                autoComplete="email"
                placeholder="nombre.apellido@empresa.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="mt-1.5 w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-navy-700 focus:outline-none"
              />
              {fieldError.email && (
                <p className="mt-1 text-xs font-medium text-red-600">{fieldError.email}</p>
              )}
            </div>

            <div>
              <label htmlFor="login-password" className="block text-xs font-semibold text-slate-700">
                Contraseña
              </label>
              <div className="relative mt-1.5">
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  placeholder="Ingresa tu contraseña"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-10 pl-3.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-navy-700 focus:outline-none"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((prev) => !prev)}
                  aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                  className="absolute top-1/2 right-3 -translate-y-1/2 text-slate-400 hover:text-slate-700"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
              {fieldError.password && (
                <p className="mt-1 text-xs font-medium text-red-600">{fieldError.password}</p>
              )}
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="mt-2 w-full rounded-xl bg-navy-800 px-4 py-3 text-sm font-bold text-white shadow-xs transition-colors hover:bg-navy-900 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {submitting ? 'Verificando credenciales…' : 'Ingresar'}
            </button>
          </form>

          <div className="mt-6 flex items-start gap-2.5 rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-xs leading-relaxed text-slate-600">
            <Shield className="mt-0.5 h-4 w-4 shrink-0 text-slate-500" />
            <span>
              Acceso protegido por rol (Empleado, Supervisor, RR.HH., Admin TI). La cuenta se
              bloquea temporalmente 15 minutos tras 5 intentos fallidos consecutivos.
            </span>
          </div>
        </div>
      </section>
    </div>
  );
}

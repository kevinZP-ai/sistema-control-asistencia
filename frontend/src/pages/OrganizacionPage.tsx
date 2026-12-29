import { useMemo, useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Building2,
  Calendar,
  CalendarClock,
  Clock,
  Edit3,
  Plus,
  Search,
  UserCheck,
  UserMinus,
  UserPlus,
  Users,
} from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { StatusBadge } from '../components/StatusBadge';
import { Modal } from '../components/Modal';
import { SlideOver } from '../components/SlideOver';
import { PaginationBar } from '../components/PaginationBar';
import { EmptyState } from '../components/EmptyState';
import { useAuth } from '../auth/AuthContext';
import { orgApi } from '../api/endpoints';
import { ApiClientError } from '../api/client';
import { formatShortDate, useServerClock } from '../hooks/useServerClock';
import { useToast } from '../hooks/useToast';
import type {
  DepartamentoResponse,
  DiaFestivoResponse,
  EmpleadoResponse,
  EstadoEmpleado,
  RolUsuario,
  TurnoResponse,
} from '../types/api';

type OrgTab = 'empleados' | 'departamentos' | 'turnos' | 'festivos';

const DAY_CHIPS: Array<{ num: number; short: string; label: string }> = [
  { num: 1, short: 'L', label: 'Lunes' },
  { num: 2, short: 'M', label: 'Martes' },
  { num: 3, short: 'X', label: 'Miércoles' },
  { num: 4, short: 'J', label: 'Jueves' },
  { num: 5, short: 'V', label: 'Viernes' },
  { num: 6, short: 'S', label: 'Sábado' },
  { num: 7, short: 'D', label: 'Domingo' },
];

const ROLE_NAMES: Record<RolUsuario, string> = {
  EMPLEADO: 'Empleado',
  SUPERVISOR: 'Supervisor',
  ADMIN_RRHH: 'Admin RR.HH.',
  ADMIN_SISTEMA: 'Admin TI',
};

function trimTime(value: string | null | undefined): string {
  if (!value) return '';
  return value.slice(0, 5);
}

function toApiTime(value: string): string {
  if (!value) return '00:00:00';
  return value.length === 5 ? `${value}:00` : value;
}

export function OrganizacionPage() {
  const { usuario } = useAuth();
  const clock = useServerClock(true);
  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const isRrhh = usuario?.rol === 'ADMIN_RRHH';

  const [activeTab, setActiveTab] = useState<OrgTab>('empleados');

  // Empleados filtros y paginación
  const [empSearch, setEmpSearch] = useState('');
  const [empDeptFilter, setEmpDeptFilter] = useState('');
  const [empStatusFilter, setEmpStatusFilter] = useState<EstadoEmpleado | ''>('');
  const [empPage, setEmpPage] = useState(0);

  // Festivos año
  const [festivoAnio, setFestivoAnio] = useState<number>(() => Number(clock.isoDate.slice(0, 4)) || 2026);

  // --- Queries ---
  const { data: departamentos = [], isLoading: loadingDepts } = useQuery({
    queryKey: ['departamentos'],
    queryFn: orgApi.listarDepartamentos,
  });

  const { data: empleadosPage, isLoading: loadingEmps } = useQuery({
    queryKey: ['empleados', empSearch, empDeptFilter, empStatusFilter, empPage],
    queryFn: () =>
      orgApi.listarEmpleados({
        q: empSearch.trim() || undefined,
        departamentoId: empDeptFilter || undefined,
        estado: empStatusFilter,
        page: empPage,
        size: 15,
      }),
  });

  const { data: empleadosActivosPage } = useQuery({
    queryKey: ['empleados', 'activos-catalogo'],
    queryFn: () => orgApi.listarEmpleados({ estado: 'ACTIVO', page: 0, size: 200 }),
    enabled: isRrhh && activeTab === 'departamentos',
  });

  const { data: turnos = [], isLoading: loadingTurnos } = useQuery({
    queryKey: ['turnos'],
    queryFn: () => orgApi.listarTurnos(false),
  });

  const { data: festivos = [], isLoading: loadingFestivos } = useQuery({
    queryKey: ['festivos', festivoAnio],
    queryFn: () => orgApi.listarFestivos({ anio: festivoAnio }),
  });

  const proximoFestivo = useMemo(() => {
    const activos = festivos.filter((f) => f.activo).sort((a, b) => a.fecha.localeCompare(b.fecha));
    return activos.find((f) => f.fecha >= clock.isoDate) ?? activos[activos.length - 1] ?? null;
  }, [festivos, clock.isoDate]);

  const empleados = empleadosPage?.content ?? [];
  const empPageNum = empleadosPage?.page?.number ?? empleadosPage?.number ?? 0;
  const empTotalPages = empleadosPage?.page?.totalPages ?? empleadosPage?.totalPages ?? 1;
  const empTotalElements = empleadosPage?.page?.totalElements ?? empleadosPage?.totalElements ?? empleados.length;
  const empPageSize = empleadosPage?.page?.size ?? empleadosPage?.size ?? 15;

  // --- Modal Empleado (Crear / Editar) ---
  const [empModalOpen, setEmpModalOpen] = useState(false);
  const [editingEmp, setEditingEmp] = useState<EmpleadoResponse | null>(null);
  const [empForm, setEmpForm] = useState({
    departamentoId: '',
    codigoEmpleado: '',
    documentoIdentidad: '',
    nombres: '',
    apellidos: '',
    cargo: '',
    telefono: '',
    fechaIngreso: clock.isoDate,
    email: '',
    password: '',
    rol: 'EMPLEADO' as RolUsuario,
  });
  const [empFormError, setEmpFormError] = useState<string | null>(null);

  const openCreateEmp = () => {
    setEditingEmp(null);
    const primerActivo = departamentos.find((d) => d.activo);
    setEmpForm({
      departamentoId: primerActivo ? String(primerActivo.id) : '',
      codigoEmpleado: '',
      documentoIdentidad: '',
      nombres: '',
      apellidos: '',
      cargo: '',
      telefono: '',
      fechaIngreso: clock.isoDate,
      email: '',
      password: '',
      rol: 'EMPLEADO',
    });
    setEmpFormError(null);
    setEmpModalOpen(true);
  };

  const openEditEmp = (emp: EmpleadoResponse) => {
    setEditingEmp(emp);
    setEmpForm({
      departamentoId: String(emp.departamentoId),
      codigoEmpleado: emp.codigoEmpleado,
      documentoIdentidad: emp.documentoIdentidad,
      nombres: emp.nombres,
      apellidos: emp.apellidos,
      cargo: emp.cargo,
      telefono: emp.telefono ?? '',
      fechaIngreso: emp.fechaIngreso,
      email: emp.email ?? '',
      password: '',
      rol: emp.rol ?? 'EMPLEADO',
    });
    setEmpFormError(null);
    setEmpModalOpen(true);
  };

  const saveEmpMutation = useMutation({
    mutationFn: () => {
      if (editingEmp) {
        return orgApi.actualizarEmpleado(editingEmp.id, {
          departamentoId: Number(empForm.departamentoId),
          codigoEmpleado: empForm.codigoEmpleado.trim(),
          documentoIdentidad: empForm.documentoIdentidad.trim(),
          nombres: empForm.nombres.trim(),
          apellidos: empForm.apellidos.trim(),
          cargo: empForm.cargo.trim(),
          telefono: empForm.telefono.trim() || undefined,
          fechaIngreso: empForm.fechaIngreso,
        });
      }
      return orgApi.crearEmpleado({
        departamentoId: Number(empForm.departamentoId),
        codigoEmpleado: empForm.codigoEmpleado.trim(),
        documentoIdentidad: empForm.documentoIdentidad.trim(),
        nombres: empForm.nombres.trim(),
        apellidos: empForm.apellidos.trim(),
        cargo: empForm.cargo.trim(),
        telefono: empForm.telefono.trim() || undefined,
        fechaIngreso: empForm.fechaIngreso,
        email: empForm.email.trim(),
        password: empForm.password,
        rol: empForm.rol,
      });
    },
    onSuccess: () => {
      showToast('success', editingEmp ? 'Empleado actualizado correctamente.' : 'Empleado creado correctamente.');
      setEmpModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ['empleados'] });
    },
    onError: (err) => {
      setEmpFormError(err instanceof ApiClientError ? err.message : 'No se pudo guardar el empleado.');
    },
  });

  const handleEmpSubmit = (e: FormEvent) => {
    e.preventDefault();
    setEmpFormError(null);
    if (!empForm.departamentoId || !empForm.codigoEmpleado.trim() || !empForm.documentoIdentidad.trim()) {
      setEmpFormError('Complete departamento, código y documento de identidad.');
      return;
    }
    if (!empForm.nombres.trim() || !empForm.apellidos.trim() || !empForm.cargo.trim()) {
      setEmpFormError('Complete nombres, apellidos y cargo.');
      return;
    }
    if (!editingEmp) {
      if (!empForm.email.trim()) {
        setEmpFormError('El correo corporativo es obligatorio.');
        return;
      }
      if (empForm.password.length < 8) {
        setEmpFormError('La contraseña inicial debe tener al menos 8 caracteres.');
        return;
      }
    }
    saveEmpMutation.mutate();
  };

  // --- Modal Inactivar Empleado ---
  const [inactivarEmpTarget, setInactivarEmpTarget] = useState<EmpleadoResponse | null>(null);
  const [fechaRetiro, setFechaRetiro] = useState(clock.isoDate);
  const [inactivarError, setInactivarError] = useState<string | null>(null);

  const inactivarEmpMutation = useMutation({
    mutationFn: () => orgApi.inactivarEmpleado(inactivarEmpTarget!.id, fechaRetiro),
    onSuccess: () => {
      showToast('success', 'Empleado inactivado de forma lógica preservando su historial.');
      setInactivarEmpTarget(null);
      queryClient.invalidateQueries({ queryKey: ['empleados'] });
    },
    onError: (err) => {
      setInactivarError(err instanceof ApiClientError ? err.message : 'No se pudo inactivar el empleado.');
    },
  });

  const handleInactivarEmp = (e: FormEvent) => {
    e.preventDefault();
    if (!inactivarEmpTarget) return;
    if (!fechaRetiro) {
      setInactivarError('Seleccione la fecha de retiro.');
      return;
    }
    if (fechaRetiro < inactivarEmpTarget.fechaIngreso) {
      setInactivarError('La fecha de retiro no puede ser anterior a la fecha de ingreso.');
      return;
    }
    setInactivarError(null);
    inactivarEmpMutation.mutate();
  };

  // --- SlideOver Asignar Turno + Historial ---
  const [shiftTargetEmp, setShiftTargetEmp] = useState<EmpleadoResponse | null>(null);
  const [asignarTurnoId, setAsignarTurnoId] = useState('');
  const [asignarFechaInicio, setAsignarFechaInicio] = useState(clock.isoDate);
  const [asignarError, setAsignarError] = useState<string | null>(null);

  const { data: historialTurnos = [], isLoading: loadingHistTurnos } = useQuery({
    queryKey: ['empleados', 'turnos', shiftTargetEmp?.id],
    queryFn: () => orgApi.historialTurnosEmpleado(shiftTargetEmp!.id),
    enabled: Boolean(shiftTargetEmp),
  });

  const openShiftDrawer = (emp: EmpleadoResponse) => {
    setShiftTargetEmp(emp);
    const activeTurno = turnos.find((t) => t.activo);
    setAsignarTurnoId(activeTurno ? String(activeTurno.id) : '');
    setAsignarFechaInicio(clock.isoDate);
    setAsignarError(null);
  };

  const asignarTurnoMutation = useMutation({
    mutationFn: () =>
      orgApi.asignarTurnoEmpleado(shiftTargetEmp!.id, {
        turnoId: Number(asignarTurnoId),
        fechaInicio: asignarFechaInicio,
      }),
    onSuccess: () => {
      showToast('success', 'Turno asignado correctamente con vigencia histórica.');
      queryClient.invalidateQueries({ queryKey: ['empleados', 'turnos', shiftTargetEmp?.id] });
    },
    onError: (err) => {
      setAsignarError(err instanceof ApiClientError ? err.message : 'No se pudo asignar el turno.');
    },
  });

  const handleAsignarTurno = (e: FormEvent) => {
    e.preventDefault();
    setAsignarError(null);
    if (!asignarTurnoId) {
      setAsignarError('Seleccione una plantilla de turno activa.');
      return;
    }
    if (!asignarFechaInicio) {
      setAsignarError('Indique la fecha de inicio de vigencia.');
      return;
    }
    asignarTurnoMutation.mutate();
  };

  // --- Modal Departamento ---
  const [deptModalOpen, setDeptModalOpen] = useState(false);
  const [editingDept, setEditingDept] = useState<DepartamentoResponse | null>(null);
  const [deptForm, setDeptForm] = useState({ codigo: '', nombre: '', descripcion: '', supervisorId: '' });
  const [deptFormError, setDeptFormError] = useState<string | null>(null);

  const openCreateDept = () => {
    setEditingDept(null);
    setDeptForm({ codigo: '', nombre: '', descripcion: '', supervisorId: '' });
    setDeptFormError(null);
    setDeptModalOpen(true);
  };

  const openEditDept = (dept: DepartamentoResponse) => {
    setEditingDept(dept);
    setDeptForm({
      codigo: dept.codigo,
      nombre: dept.nombre,
      descripcion: dept.descripcion ?? '',
      supervisorId: dept.supervisorId ? String(dept.supervisorId) : '',
    });
    setDeptFormError(null);
    setDeptModalOpen(true);
  };

  const saveDeptMutation = useMutation({
    mutationFn: () => {
      const payload = {
        codigo: deptForm.codigo.trim().toUpperCase(),
        nombre: deptForm.nombre.trim(),
        descripcion: deptForm.descripcion.trim() || undefined,
        supervisorId: deptForm.supervisorId ? Number(deptForm.supervisorId) : null,
      };
      return editingDept ? orgApi.actualizarDepartamento(editingDept.id, payload) : orgApi.crearDepartamento(payload);
    },
    onSuccess: () => {
      showToast('success', editingDept ? 'Departamento actualizado.' : 'Departamento creado.');
      setDeptModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ['departamentos'] });
    },
    onError: (err) => {
      setDeptFormError(err instanceof ApiClientError ? err.message : 'No se pudo guardar el departamento.');
    },
  });

  const handleDeptSubmit = (e: FormEvent) => {
    e.preventDefault();
    setDeptFormError(null);
    if (!deptForm.codigo.trim() || !deptForm.nombre.trim()) {
      setDeptFormError('Código y nombre del departamento son obligatorios.');
      return;
    }
    saveDeptMutation.mutate();
  };

  const [supTargetDept, setSupTargetDept] = useState<DepartamentoResponse | null>(null);
  const [supSelectedId, setSupSelectedId] = useState('');

  const assignSupMutation = useMutation({
    mutationFn: () =>
      orgApi.asignarSupervisor(supTargetDept!.id, supSelectedId ? Number(supSelectedId) : null),
    onSuccess: () => {
      showToast('success', 'Supervisor de departamento actualizado.');
      setSupTargetDept(null);
      queryClient.invalidateQueries({ queryKey: ['departamentos'] });
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo asignar el supervisor.');
    },
  });

  const inactivarDeptMutation = useMutation({
    mutationFn: (id: number) => orgApi.inactivarDepartamento(id),
    onSuccess: () => {
      showToast('success', 'Departamento inactivado.');
      queryClient.invalidateQueries({ queryKey: ['departamentos'] });
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo inactivar el departamento.');
    },
  });

  // --- Modal Plantilla de Turno (sin tolerancia) ---
  const [turnoModalOpen, setTurnoModalOpen] = useState(false);
  const [editingTurno, setEditingTurno] = useState<TurnoResponse | null>(null);
  const [turnoForm, setTurnoForm] = useState({
    nombre: '',
    horaEntrada: '08:00',
    horaSalida: '17:00',
    diasLaborables: [1, 2, 3, 4, 5] as number[],
  });
  const [turnoFormError, setTurnoFormError] = useState<string | null>(null);

  const openCreateTurno = () => {
    setEditingTurno(null);
    setTurnoForm({ nombre: '', horaEntrada: '08:00', horaSalida: '17:00', diasLaborables: [1, 2, 3, 4, 5] });
    setTurnoFormError(null);
    setTurnoModalOpen(true);
  };

  const openEditTurno = (t: TurnoResponse) => {
    setEditingTurno(t);
    setTurnoForm({
      nombre: t.nombre,
      horaEntrada: trimTime(t.horaEntrada),
      horaSalida: trimTime(t.horaSalida),
      diasLaborables: [...t.diasLaborables],
    });
    setTurnoFormError(null);
    setTurnoModalOpen(true);
  };

  const toggleTurnoDay = (dayNum: number) => {
    setTurnoForm((prev) => {
      const exists = prev.diasLaborables.includes(dayNum);
      const next = exists
        ? prev.diasLaborables.filter((d) => d !== dayNum)
        : [...prev.diasLaborables, dayNum].sort((a, b) => a - b);
      return { ...prev, diasLaborables: next };
    });
  };

  const saveTurnoMutation = useMutation({
    mutationFn: () => {
      const payload = {
        nombre: turnoForm.nombre.trim(),
        horaEntrada: toApiTime(turnoForm.horaEntrada),
        horaSalida: toApiTime(turnoForm.horaSalida),
        diasLaborables: turnoForm.diasLaborables,
      };
      return editingTurno ? orgApi.actualizarTurno(editingTurno.id, payload) : orgApi.crearTurno(payload);
    },
    onSuccess: () => {
      showToast('success', editingTurno ? 'Turno actualizado.' : 'Plantilla de turno creada.');
      setTurnoModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ['turnos'] });
    },
    onError: (err) => {
      setTurnoFormError(err instanceof ApiClientError ? err.message : 'No se pudo guardar el turno.');
    },
  });

  const handleTurnoSubmit = (e: FormEvent) => {
    e.preventDefault();
    setTurnoFormError(null);
    if (!turnoForm.nombre.trim()) {
      setTurnoFormError('El nombre del turno es obligatorio.');
      return;
    }
    if (!turnoForm.horaEntrada || !turnoForm.horaSalida || turnoForm.horaSalida <= turnoForm.horaEntrada) {
      setTurnoFormError('La hora de salida debe ser posterior a la hora de entrada.');
      return;
    }
    if (turnoForm.diasLaborables.length === 0) {
      setTurnoFormError('Seleccione al menos un día laborable.');
      return;
    }
    saveTurnoMutation.mutate();
  };

  const inactivarTurnoMutation = useMutation({
    mutationFn: (id: number) => orgApi.inactivarTurno(id),
    onSuccess: () => {
      showToast('success', 'Plantilla de turno inactivada.');
      queryClient.invalidateQueries({ queryKey: ['turnos'] });
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo inactivar el turno.');
    },
  });

  // --- Modal Día Festivo ---
  const [festivoModalOpen, setFestivoModalOpen] = useState(false);
  const [editingFestivo, setEditingFestivo] = useState<DiaFestivoResponse | null>(null);
  const [festivoForm, setFestivoForm] = useState({ fecha: clock.isoDate, nombre: '', descripcion: '' });
  const [festivoFormError, setFestivoFormError] = useState<string | null>(null);

  const openCreateFestivo = () => {
    setEditingFestivo(null);
    setFestivoForm({ fecha: `${festivoAnio}-01-01`, nombre: '', descripcion: '' });
    setFestivoFormError(null);
    setFestivoModalOpen(true);
  };

  const openEditFestivo = (f: DiaFestivoResponse) => {
    setEditingFestivo(f);
    setFestivoForm({ fecha: f.fecha, nombre: f.nombre, descripcion: f.descripcion ?? '' });
    setFestivoFormError(null);
    setFestivoModalOpen(true);
  };

  const saveFestivoMutation = useMutation({
    mutationFn: () => {
      const payload = {
        fecha: festivoForm.fecha,
        nombre: festivoForm.nombre.trim(),
        descripcion: festivoForm.descripcion.trim() || undefined,
      };
      return editingFestivo ? orgApi.actualizarFestivo(editingFestivo.id, payload) : orgApi.crearFestivo(payload);
    },
    onSuccess: () => {
      showToast('success', editingFestivo ? 'Día festivo actualizado.' : 'Día festivo registrado.');
      setFestivoModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ['festivos'] });
    },
    onError: (err) => {
      setFestivoFormError(err instanceof ApiClientError ? err.message : 'No se pudo guardar el día festivo.');
    },
  });

  const handleFestivoSubmit = (e: FormEvent) => {
    e.preventDefault();
    setFestivoFormError(null);
    if (!festivoForm.fecha || !festivoForm.nombre.trim()) {
      setFestivoFormError('Fecha y nombre del festivo son obligatorios.');
      return;
    }
    saveFestivoMutation.mutate();
  };

  const inactivarFestivoMutation = useMutation({
    mutationFn: (id: number) => orgApi.inactivarFestivo(id),
    onSuccess: () => {
      showToast('success', 'Día festivo inactivado.');
      queryClient.invalidateQueries({ queryKey: ['festivos'] });
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo inactivar el festivo.');
    },
  });

  const activeTurnos = useMemo(() => turnos.filter((t) => t.activo), [turnos]);
  const empleadosActivos = empleadosActivosPage?.content ?? empleados.filter((e) => e.estado === 'ACTIVO');

  return (
    <AppShell
      title="Empleados, Turnos y Festivos"
      actions={
        isRrhh ? (
          activeTab === 'empleados' ? (
            <button
              type="button"
              onClick={openCreateEmp}
              className="inline-flex items-center gap-1.5 rounded-lg bg-navy-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-navy-800"
            >
              <UserPlus className="h-3.5 w-3.5" />
              Nuevo Empleado
            </button>
          ) : activeTab === 'departamentos' ? (
            <button
              type="button"
              onClick={openCreateDept}
              className="inline-flex items-center gap-1.5 rounded-lg bg-navy-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-navy-800"
            >
              <Plus className="h-3.5 w-3.5" />
              Nuevo Departamento
            </button>
          ) : activeTab === 'turnos' ? (
            <button
              type="button"
              onClick={openCreateTurno}
              className="inline-flex items-center gap-1.5 rounded-lg bg-navy-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-navy-800"
            >
              <Plus className="h-3.5 w-3.5" />
              Nuevo Turno
            </button>
          ) : (
            <button
              type="button"
              onClick={openCreateFestivo}
              className="inline-flex items-center gap-1.5 rounded-lg bg-navy-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-navy-800"
            >
              <Plus className="h-3.5 w-3.5" />
              Nuevo Festivo
            </button>
          )
        ) : (
          <span className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-medium text-slate-600">
            Modo consulta
          </span>
        )
      }
    >
      {/* Tabs + próximo festivo */}
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 pb-3">
        <div role="tablist" aria-label="Secciones de organización" className="flex flex-wrap items-center gap-1.5">
          {[
            { id: 'empleados' as OrgTab, label: 'Empleados', icon: Users, count: empTotalElements },
            { id: 'departamentos' as OrgTab, label: 'Departamentos', icon: Building2, count: departamentos.length },
            { id: 'turnos' as OrgTab, label: 'Plantillas de Turnos', icon: Clock, count: turnos.length },
            { id: 'festivos' as OrgTab, label: 'Días Festivos', icon: Calendar, count: festivos.length },
          ].map((tab) => {
            const Icon = tab.icon;
            const selected = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={selected}
                onClick={() => setActiveTab(tab.id)}
                className={`inline-flex items-center gap-2 rounded-xl px-3.5 py-2 text-sm font-semibold transition-colors ${
                  selected
                    ? 'bg-navy-900 text-white shadow-xs'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`}
              >
                <Icon className="h-4 w-4" />
                <span>{tab.label}</span>
                <span
                  className={`tabular-nums rounded-full px-1.5 py-0.5 text-[11px] font-bold ${
                    selected ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-600'
                  }`}
                >
                  {tab.count}
                </span>
              </button>
            );
          })}
        </div>

        {proximoFestivo && (
          <div className="inline-flex items-center gap-2 rounded-xl border border-sky-200 bg-sky-50 px-3 py-1.5 text-xs text-sky-900">
            <Calendar className="h-3.5 w-3.5 text-sky-600" />
            <span>
              Festivo registrado: <strong>{proximoFestivo.nombre}</strong> (
              <span className="tabular-nums">{formatShortDate(proximoFestivo.fecha)}</span>)
            </span>
          </div>
        )}
      </div>

      {/* TAB 1: EMPLEADOS */}
      {activeTab === 'empleados' && (
        <div className="rounded-2xl border border-slate-200 bg-white shadow-xs">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 p-4">
            <div className="relative min-w-[240px] flex-1 max-w-md">
              <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                type="text"
                value={empSearch}
                onChange={(e) => {
                  setEmpSearch(e.target.value);
                  setEmpPage(0);
                }}
                placeholder="Buscar por nombre, código o documento..."
                aria-label="Buscar empleado"
                className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2 pr-3 pl-9 text-sm text-slate-900 focus:border-navy-600 focus:bg-white focus:outline-none"
              />
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <select
                value={empDeptFilter}
                onChange={(e) => {
                  setEmpDeptFilter(e.target.value);
                  setEmpPage(0);
                }}
                aria-label="Filtrar por departamento"
                className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-700"
              >
                <option value="">Todos los departamentos</option>
                {departamentos.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.nombre}
                  </option>
                ))}
              </select>

              <select
                value={empStatusFilter}
                onChange={(e) => {
                  setEmpStatusFilter(e.target.value as EstadoEmpleado | '');
                  setEmpPage(0);
                }}
                aria-label="Filtrar por estado"
                className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-700"
              >
                <option value="">Todos los estados</option>
                <option value="ACTIVO">Activo</option>
                <option value="INACTIVO">Inactivo</option>
                <option value="SUSPENDIDO">Suspendido</option>
              </select>
            </div>
          </div>

          {loadingEmps ? (
            <div className="p-8 text-center text-sm text-slate-500">Cargando directorio de empleados...</div>
          ) : empleados.length === 0 ? (
            <div className="p-6">
              <EmptyState
                title="No se encontraron empleados"
                description="Ajusta los filtros de búsqueda o registra un nuevo colaborador."
              />
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead>
                    <tr className="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                      <th className="px-4 py-3">Colaborador</th>
                      <th className="px-4 py-3">Documento / Correo</th>
                      <th className="px-4 py-3">Departamento / Cargo</th>
                      <th className="px-4 py-3">Rol</th>
                      <th className="px-4 py-3">Ingreso / Estado</th>
                      <th className="px-4 py-3 text-right">Acciones</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {empleados.map((emp) => (
                      <tr key={emp.id} className="hover:bg-slate-50/70">
                        <td className="px-4 py-3.5">
                          <div className="font-semibold text-slate-900">
                            {emp.nombres} {emp.apellidos}
                          </div>
                          <div className="tabular-nums text-xs text-slate-500">{emp.codigoEmpleado}</div>
                        </td>
                        <td className="px-4 py-3.5">
                          <div className="tabular-nums text-xs font-medium text-slate-800">
                            {emp.documentoIdentidad}
                          </div>
                          <div className="text-xs text-slate-500">{emp.email ?? 'Sin usuario'}</div>
                        </td>
                        <td className="px-4 py-3.5">
                          <div className="text-xs font-semibold text-slate-800">{emp.departamentoNombre}</div>
                          <div className="text-xs text-slate-500">{emp.cargo}</div>
                        </td>
                        <td className="px-4 py-3.5">
                          <span className="rounded-md bg-slate-100 px-2 py-0.5 text-xs font-semibold text-slate-700">
                            {emp.rol ? ROLE_NAMES[emp.rol] : '—'}
                          </span>
                        </td>
                        <td className="px-4 py-3.5">
                          <div className="mb-1">
                            <StatusBadge status={emp.estado} />
                          </div>
                          <div className="tabular-nums text-[11px] text-slate-500">
                            Ingreso: {formatShortDate(emp.fechaIngreso)}
                            {emp.fechaRetiro && ` · Retiro: ${formatShortDate(emp.fechaRetiro)}`}
                          </div>
                        </td>
                        <td className="px-4 py-3.5 text-right">
                          <div className="inline-flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => openShiftDrawer(emp)}
                              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-navy-800 hover:bg-blue-50"
                            >
                              <CalendarClock className="h-3.5 w-3.5" />
                              Turnos
                            </button>
                            {isRrhh && (
                              <>
                                <button
                                  type="button"
                                  onClick={() => openEditEmp(emp)}
                                  aria-label={`Editar ${emp.nombres} ${emp.apellidos}`}
                                  className="rounded-lg border border-slate-200 bg-white p-1.5 text-slate-600 hover:bg-slate-100 hover:text-slate-900"
                                >
                                  <Edit3 className="h-3.5 w-3.5" />
                                </button>
                                {emp.estado === 'ACTIVO' && (
                                  <button
                                    type="button"
                                    onClick={() => {
                                      setInactivarEmpTarget(emp);
                                      setFechaRetiro(clock.isoDate);
                                      setInactivarError(null);
                                    }}
                                    aria-label={`Inactivar ${emp.nombres} ${emp.apellidos}`}
                                    className="rounded-lg border border-red-200 bg-white p-1.5 text-red-600 hover:bg-red-50"
                                  >
                                    <UserMinus className="h-3.5 w-3.5" />
                                  </button>
                                )}
                              </>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <PaginationBar
                page={empPageNum}
                totalPages={empTotalPages}
                totalElements={empTotalElements}
                size={empPageSize}
                onPageChange={setEmpPage}
              />
            </>
          )}
        </div>
      )}

      {/* TAB 2: DEPARTAMENTOS */}
      {activeTab === 'departamentos' && (
        <div className="rounded-2xl border border-slate-200 bg-white shadow-xs">
          {loadingDepts ? (
            <div className="p-8 text-center text-sm text-slate-500">Cargando departamentos...</div>
          ) : departamentos.length === 0 ? (
            <div className="p-6">
              <EmptyState title="Sin departamentos" description="Crea los departamentos organizacionales de la empresa." />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                    <th className="px-4 py-3">Código</th>
                    <th className="px-4 py-3">Departamento</th>
                    <th className="px-4 py-3">Supervisor asignado</th>
                    <th className="px-4 py-3">Estado</th>
                    {isRrhh && <th className="px-4 py-3 text-right">Acciones</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {departamentos.map((dept) => (
                    <tr key={dept.id} className="hover:bg-slate-50/70">
                      <td className="tabular-nums px-4 py-3.5 text-xs font-bold text-navy-900">{dept.codigo}</td>
                      <td className="px-4 py-3.5">
                        <div className="font-semibold text-slate-900">{dept.nombre}</div>
                        {dept.descripcion && <div className="text-xs text-slate-500">{dept.descripcion}</div>}
                      </td>
                      <td className="px-4 py-3.5 text-xs font-medium text-slate-700">
                        {dept.supervisorNombre ?? <span className="text-slate-400">Sin supervisor asignado</span>}
                      </td>
                      <td className="px-4 py-3.5">
                        <StatusBadge status={dept.activo ? 'ACTIVO' : 'INACTIVO'} />
                      </td>
                      {isRrhh && (
                        <td className="px-4 py-3.5 text-right">
                          <div className="inline-flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => {
                                setSupTargetDept(dept);
                                setSupSelectedId(dept.supervisorId ? String(dept.supervisorId) : '');
                              }}
                              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                            >
                              <UserCheck className="h-3.5 w-3.5" />
                              Supervisor
                            </button>
                            <button
                              type="button"
                              onClick={() => openEditDept(dept)}
                              className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                            >
                              Editar
                            </button>
                            {dept.activo && (
                              <button
                                type="button"
                                onClick={() => inactivarDeptMutation.mutate(dept.id)}
                                className="rounded-lg border border-red-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-red-600 hover:bg-red-50"
                              >
                                Inactivar
                              </button>
                            )}
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* TAB 3: PLANTILLAS DE TURNOS (SIN TOLERANCIA) */}
      {activeTab === 'turnos' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-blue-200 bg-blue-50/70 px-4 py-3 text-xs text-navy-900">
            <div className="flex items-center gap-2">
              <Clock className="h-4 w-4 shrink-0 text-navy-700" />
              <span>
                <strong>Regla institucional de puntualidad estricta (sin tiempo de tolerancia):</strong> cualquier
                marcación de entrada posterior a la hora programada registra retardo desde el primer segundo.
              </span>
            </div>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white shadow-xs">
            {loadingTurnos ? (
              <div className="p-8 text-center text-sm text-slate-500">Cargando plantillas de turnos...</div>
            ) : turnos.length === 0 ? (
              <div className="p-6">
                <EmptyState title="Sin turnos definidos" description="Crea al menos una plantilla de horario laboral." />
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead>
                    <tr className="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                      <th className="px-4 py-3">Nombre del turno</th>
                      <th className="px-4 py-3">Horario oficial</th>
                      <th className="px-4 py-3">Días laborables</th>
                      <th className="px-4 py-3">Estado</th>
                      {isRrhh && <th className="px-4 py-3 text-right">Acciones</th>}
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {turnos.map((turno) => (
                      <tr key={turno.id} className="hover:bg-slate-50/70">
                        <td className="px-4 py-3.5 font-semibold text-slate-900">{turno.nombre}</td>
                        <td className="tabular-nums px-4 py-3.5 text-sm font-bold text-navy-900">
                          {trimTime(turno.horaEntrada)} – {trimTime(turno.horaSalida)}
                        </td>
                        <td className="px-4 py-3.5">
                          <div className="flex items-center gap-1">
                            {DAY_CHIPS.map((d) => {
                              const active = turno.diasLaborables.includes(d.num);
                              return (
                                <span
                                  key={d.num}
                                  title={d.label}
                                  className={`flex h-6 w-6 items-center justify-center rounded-md text-[11px] font-bold ${
                                    active
                                      ? 'bg-navy-900 text-white'
                                      : 'bg-slate-100 text-slate-400'
                                  }`}
                                >
                                  {d.short}
                                </span>
                              );
                            })}
                          </div>
                        </td>
                        <td className="px-4 py-3.5">
                          <StatusBadge status={turno.activo ? 'ACTIVO' : 'INACTIVO'} />
                        </td>
                        {isRrhh && (
                          <td className="px-4 py-3.5 text-right">
                            <div className="inline-flex items-center gap-1.5">
                              <button
                                type="button"
                                onClick={() => openEditTurno(turno)}
                                className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                              >
                                Editar
                              </button>
                              {turno.activo && (
                                <button
                                  type="button"
                                  onClick={() => inactivarTurnoMutation.mutate(turno.id)}
                                  className="rounded-lg border border-red-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-red-600 hover:bg-red-50"
                                >
                                  Inactivar
                                </button>
                              )}
                            </div>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      {/* TAB 4: DÍAS FESTIVOS */}
      {activeTab === 'festivos' && (
        <div className="rounded-2xl border border-slate-200 bg-white shadow-xs">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 p-4">
            <div className="text-xs text-slate-600">
              Los días festivos activos se excluyen automáticamente del cierre diario de ausencias y de las jornadas
              esperadas en reportes.
            </div>
            <div className="flex items-center gap-2">
              <label htmlFor="festivo-anio" className="text-xs font-semibold text-slate-700">
                Año
              </label>
              <select
                id="festivo-anio"
                value={festivoAnio}
                onChange={(e) => setFestivoAnio(Number(e.target.value))}
                className="tabular-nums rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-800"
              >
                {[2025, 2026, 2027, 2028].map((y) => (
                  <option key={y} value={y}>
                    {y}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {loadingFestivos ? (
            <div className="p-8 text-center text-sm text-slate-500">Cargando calendario de días festivos...</div>
          ) : festivos.length === 0 ? (
            <div className="p-6">
              <EmptyState
                title={`Sin días festivos en ${festivoAnio}`}
                description="Registra los festivos oficiales del calendario para evitar falsos ausentismos."
              />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                    <th className="px-4 py-3">Fecha</th>
                    <th className="px-4 py-3">Festivo</th>
                    <th className="px-4 py-3">Descripción</th>
                    <th className="px-4 py-3">Estado</th>
                    {isRrhh && <th className="px-4 py-3 text-right">Acciones</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {festivos.map((f) => (
                    <tr key={f.id} className="hover:bg-slate-50/70">
                      <td className="tabular-nums px-4 py-3.5 text-xs font-bold text-navy-900">
                        {formatShortDate(f.fecha)}
                      </td>
                      <td className="px-4 py-3.5 font-semibold text-slate-900">{f.nombre}</td>
                      <td className="px-4 py-3.5 text-xs text-slate-500">{f.descripcion ?? '—'}</td>
                      <td className="px-4 py-3.5">
                        <StatusBadge status={f.activo ? 'ACTIVO' : 'INACTIVO'} />
                      </td>
                      {isRrhh && (
                        <td className="px-4 py-3.5 text-right">
                          <div className="inline-flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => openEditFestivo(f)}
                              className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                            >
                              Editar
                            </button>
                            {f.activo && (
                              <button
                                type="button"
                                onClick={() => inactivarFestivoMutation.mutate(f.id)}
                                className="rounded-lg border border-red-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-red-600 hover:bg-red-50"
                              >
                                Inactivar
                              </button>
                            )}
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* MODAL CREAR/EDITAR EMPLEADO */}
      <Modal
        open={empModalOpen}
        title={editingEmp ? 'Editar empleado' : 'Registrar nuevo empleado'}
        subtitle={
          editingEmp
            ? 'Actualiza los datos laborales y el departamento asignado al colaborador.'
            : 'El alta crea simultáneamente el perfil laboral y la cuenta de acceso corporativa.'
        }
        onClose={() => setEmpModalOpen(false)}
        maxWidthClass="max-w-2xl"
      >
        <form onSubmit={handleEmpSubmit} className="space-y-4">
          {empFormError && (
            <div role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
              {empFormError}
            </div>
          )}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="emp-dept" className="block text-xs font-semibold text-slate-700">
                Departamento
              </label>
              <select
                id="emp-dept"
                value={empForm.departamentoId}
                onChange={(e) => setEmpForm({ ...empForm, departamentoId: e.target.value })}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              >
                <option value="">Seleccione...</option>
                {departamentos
                  .filter((d) => d.activo)
                  .map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.nombre}
                    </option>
                  ))}
              </select>
            </div>
            <div>
              <label htmlFor="emp-codigo" className="block text-xs font-semibold text-slate-700">
                Código de empleado
              </label>
              <input
                id="emp-codigo"
                type="text"
                value={empForm.codigoEmpleado}
                onChange={(e) => setEmpForm({ ...empForm, codigoEmpleado: e.target.value })}
                placeholder="Ej. EMP-010"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
            <div>
              <label htmlFor="emp-nombres" className="block text-xs font-semibold text-slate-700">
                Nombres
              </label>
              <input
                id="emp-nombres"
                type="text"
                value={empForm.nombres}
                onChange={(e) => setEmpForm({ ...empForm, nombres: e.target.value })}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
            <div>
              <label htmlFor="emp-apellidos" className="block text-xs font-semibold text-slate-700">
                Apellidos
              </label>
              <input
                id="emp-apellidos"
                type="text"
                value={empForm.apellidos}
                onChange={(e) => setEmpForm({ ...empForm, apellidos: e.target.value })}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
            <div>
              <label htmlFor="emp-doc" className="block text-xs font-semibold text-slate-700">
                Documento de identidad
              </label>
              <input
                id="emp-doc"
                type="text"
                value={empForm.documentoIdentidad}
                onChange={(e) => setEmpForm({ ...empForm, documentoIdentidad: e.target.value })}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
            <div>
              <label htmlFor="emp-cargo" className="block text-xs font-semibold text-slate-700">
                Cargo
              </label>
              <input
                id="emp-cargo"
                type="text"
                value={empForm.cargo}
                onChange={(e) => setEmpForm({ ...empForm, cargo: e.target.value })}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
            <div>
              <label htmlFor="emp-tel" className="block text-xs font-semibold text-slate-700">
                Teléfono (opcional)
              </label>
              <input
                id="emp-tel"
                type="text"
                value={empForm.telefono}
                onChange={(e) => setEmpForm({ ...empForm, telefono: e.target.value })}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
              />
            </div>
            <div>
              <label htmlFor="emp-ingreso" className="block text-xs font-semibold text-slate-700">
                Fecha de ingreso
              </label>
              <input
                id="emp-ingreso"
                type="date"
                value={empForm.fechaIngreso}
                onChange={(e) => setEmpForm({ ...empForm, fechaIngreso: e.target.value })}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
          </div>

          {!editingEmp && (
            <div className="grid grid-cols-1 gap-4 border-t border-slate-200 pt-4 sm:grid-cols-3">
              <div>
                <label htmlFor="emp-email" className="block text-xs font-semibold text-slate-700">
                  Correo corporativo
                </label>
                <input
                  id="emp-email"
                  type="email"
                  value={empForm.email}
                  onChange={(e) => setEmpForm({ ...empForm, email: e.target.value })}
                  placeholder="nombre@empresa.com"
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                  required
                />
              </div>
              <div>
                <label htmlFor="emp-pass" className="block text-xs font-semibold text-slate-700">
                  Contraseña inicial
                </label>
                <input
                  id="emp-pass"
                  type="password"
                  value={empForm.password}
                  onChange={(e) => setEmpForm({ ...empForm, password: e.target.value })}
                  placeholder="Mínimo 8 caracteres"
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                  required
                />
              </div>
              <div>
                <label htmlFor="emp-rol" className="block text-xs font-semibold text-slate-700">
                  Rol asignado
                </label>
                <select
                  id="emp-rol"
                  value={empForm.rol}
                  onChange={(e) => setEmpForm({ ...empForm, rol: e.target.value as RolUsuario })}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                >
                  <option value="EMPLEADO">Empleado</option>
                  <option value="SUPERVISOR">Supervisor</option>
                  <option value="ADMIN_RRHH">Admin RR.HH.</option>
                </select>
              </div>
            </div>
          )}

          <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
            <button
              type="button"
              onClick={() => setEmpModalOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={saveEmpMutation.isPending}
              className="rounded-xl bg-navy-900 px-4 py-2 text-xs font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
            >
              {saveEmpMutation.isPending ? 'Guardando...' : editingEmp ? 'Guardar cambios' : 'Crear empleado'}
            </button>
          </div>
        </form>
      </Modal>

      {/* MODAL INACTIVAR EMPLEADO */}
      <Modal
        open={Boolean(inactivarEmpTarget)}
        title="Inactivar empleado"
        subtitle="El borrado es lógico: se desactiva el acceso conservando todo el historial de asistencia."
        onClose={() => setInactivarEmpTarget(null)}
      >
        {inactivarEmpTarget && (
          <form onSubmit={handleInactivarEmp} className="space-y-4">
            <p className="text-sm text-slate-700">
              Confirme la fecha de retiro de{' '}
              <strong>
                {inactivarEmpTarget.nombres} {inactivarEmpTarget.apellidos}
              </strong>{' '}
              ({inactivarEmpTarget.codigoEmpleado}).
            </p>
            {inactivarError && (
              <div role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
                {inactivarError}
              </div>
            )}
            <div>
              <label htmlFor="emp-retiro" className="block text-xs font-semibold text-slate-700">
                Fecha de retiro
              </label>
              <input
                id="emp-retiro"
                type="date"
                value={fechaRetiro}
                onChange={(e) => setFechaRetiro(e.target.value)}
                min={inactivarEmpTarget.fechaIngreso}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setInactivarEmpTarget(null)}
                className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={inactivarEmpMutation.isPending}
                className="rounded-xl bg-red-600 px-4 py-2 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-50"
              >
                {inactivarEmpMutation.isPending ? 'Inactivando...' : 'Confirmar inactivación'}
              </button>
            </div>
          </form>
        )}
      </Modal>

      {/* SLIDEOVER ASIGNAR TURNO + HISTORIAL */}
      <SlideOver
        open={Boolean(shiftTargetEmp)}
        title="Asignación e historial de turnos"
        subtitle={
          shiftTargetEmp
            ? `${shiftTargetEmp.nombres} ${shiftTargetEmp.apellidos} · ${shiftTargetEmp.codigoEmpleado}`
            : undefined
        }
        onClose={() => setShiftTargetEmp(null)}
      >
        {shiftTargetEmp && (
          <div className="space-y-6">
            {isRrhh && (
              <form onSubmit={handleAsignarTurno} className="space-y-4 rounded-xl border border-slate-200 bg-slate-50/70 p-4">
                <h3 className="text-sm font-bold text-slate-900">Asignar nuevo turno</h3>
                {asignarError && (
                  <div role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-xs font-medium text-red-700">
                    {asignarError}
                  </div>
                )}
                <div>
                  <label htmlFor="asig-turno" className="block text-xs font-semibold text-slate-700">
                    Plantilla de turno
                  </label>
                  <select
                    id="asig-turno"
                    value={asignarTurnoId}
                    onChange={(e) => setAsignarTurnoId(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900"
                    required
                  >
                    <option value="">Seleccione un turno...</option>
                    {activeTurnos.map((t) => (
                      <option key={t.id} value={t.id}>
                        {t.nombre} ({trimTime(t.horaEntrada)} – {trimTime(t.horaSalida)})
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label htmlFor="asig-inicio" className="block text-xs font-semibold text-slate-700">
                    Fecha de inicio de vigencia
                  </label>
                  <input
                    id="asig-inicio"
                    type="date"
                    value={asignarFechaInicio}
                    onChange={(e) => setAsignarFechaInicio(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900"
                    required
                  />
                </div>
                <p className="rounded-lg border border-blue-200 bg-blue-50 px-3 py-2 text-[11px] text-navy-800">
                  El turno anterior se cerrará automáticamente el día previo sin afectar el historial.
                </p>
                <button
                  type="submit"
                  disabled={asignarTurnoMutation.isPending}
                  className="w-full rounded-xl bg-navy-900 px-4 py-2.5 text-xs font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
                >
                  {asignarTurnoMutation.isPending ? 'Asignando...' : 'Asignar turno'}
                </button>
              </form>
            )}

            <div>
              <h3 className="mb-3 text-xs font-bold tracking-wide text-slate-500 uppercase">
                Historial de vigencias
              </h3>
              {loadingHistTurnos ? (
                <div className="text-xs text-slate-500">Cargando historial...</div>
              ) : historialTurnos.length === 0 ? (
                <div className="rounded-xl border border-dashed border-slate-200 p-4 text-center text-xs text-slate-500">
                  Este empleado aún no tiene turnos asignados.
                </div>
              ) : (
                <ol className="space-y-3">
                  {historialTurnos.map((item) => {
                    const isCurrent = item.fechaFin === null;
                    return (
                      <li
                        key={item.id}
                        className={`rounded-xl border p-3.5 ${
                          isCurrent ? 'border-blue-200 bg-blue-50/50' : 'border-slate-200 bg-white'
                        }`}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-sm font-bold text-slate-900">{item.turnoNombre}</span>
                          {isCurrent ? (
                            <span className="rounded-full bg-emerald-100 px-2 py-0.5 text-[11px] font-bold text-emerald-800">
                              Vigente
                            </span>
                          ) : (
                            <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-semibold text-slate-600">
                              Histórico
                            </span>
                          )}
                        </div>
                        <div className="tabular-nums mt-1 text-xs text-slate-600">
                          Desde {formatShortDate(item.fechaInicio)} hasta{' '}
                          {item.fechaFin ? formatShortDate(item.fechaFin) : 'vigencia indefinida'}
                        </div>
                      </li>
                    );
                  })}
                </ol>
              )}
            </div>
          </div>
        )}
      </SlideOver>

      {/* MODAL DEPARTAMENTO */}
      <Modal
        open={deptModalOpen}
        title={editingDept ? 'Editar departamento' : 'Nuevo departamento'}
        onClose={() => setDeptModalOpen(false)}
      >
        <form onSubmit={handleDeptSubmit} className="space-y-4">
          {deptFormError && (
            <div role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
              {deptFormError}
            </div>
          )}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="dept-codigo" className="block text-xs font-semibold text-slate-700">
                Código
              </label>
              <input
                id="dept-codigo"
                type="text"
                value={deptForm.codigo}
                onChange={(e) => setDeptForm({ ...deptForm, codigo: e.target.value })}
                placeholder="Ej. FIN"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm uppercase"
                required
              />
            </div>
            <div>
              <label htmlFor="dept-nombre" className="block text-xs font-semibold text-slate-700">
                Nombre
              </label>
              <input
                id="dept-nombre"
                type="text"
                value={deptForm.nombre}
                onChange={(e) => setDeptForm({ ...deptForm, nombre: e.target.value })}
                placeholder="Ej. Finanzas"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                required
              />
            </div>
          </div>
          <div>
            <label htmlFor="dept-desc" className="block text-xs font-semibold text-slate-700">
              Descripción (opcional)
            </label>
            <textarea
              id="dept-desc"
              rows={2}
              value={deptForm.descripcion}
              onChange={(e) => setDeptForm({ ...deptForm, descripcion: e.target.value })}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label htmlFor="dept-sup" className="block text-xs font-semibold text-slate-700">
              Supervisor (opcional)
            </label>
            <select
              id="dept-sup"
              value={deptForm.supervisorId}
              onChange={(e) => setDeptForm({ ...deptForm, supervisorId: e.target.value })}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
            >
              <option value="">Sin supervisor asignado</option>
              {empleadosActivos.map((e) => (
                <option key={e.id} value={e.id}>
                  {e.nombres} {e.apellidos} ({e.codigoEmpleado})
                </option>
              ))}
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setDeptModalOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={saveDeptMutation.isPending}
              className="rounded-xl bg-navy-900 px-4 py-2 text-xs font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
            >
              {saveDeptMutation.isPending ? 'Guardando...' : 'Guardar departamento'}
            </button>
          </div>
        </form>
      </Modal>

      {/* MODAL ASIGNAR SUPERVISOR */}
      <Modal
        open={Boolean(supTargetDept)}
        title="Asignar supervisor"
        subtitle={supTargetDept ? `Departamento: ${supTargetDept.nombre}` : undefined}
        onClose={() => setSupTargetDept(null)}
      >
        {supTargetDept && (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              assignSupMutation.mutate();
            }}
            className="space-y-4"
          >
            <div>
              <label htmlFor="sup-select" className="block text-xs font-semibold text-slate-700">
                Empleado supervisor activo
              </label>
              <select
                id="sup-select"
                value={supSelectedId}
                onChange={(e) => setSupSelectedId(e.target.value)}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              >
                <option value="">Sin supervisor</option>
                {empleadosActivos.map((e) => (
                  <option key={e.id} value={e.id}>
                    {e.nombres} {e.apellidos} ({e.codigoEmpleado})
                  </option>
                ))}
              </select>
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setSupTargetDept(null)}
                className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={assignSupMutation.isPending}
                className="rounded-xl bg-navy-900 px-4 py-2 text-xs font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
              >
                Guardar supervisor
              </button>
            </div>
          </form>
        )}
      </Modal>

      {/* MODAL CREAR / EDITAR TURNO (SIN TOLERANCIA) */}
      <Modal
        open={turnoModalOpen}
        title={editingTurno ? 'Editar plantilla de turno' : 'Nueva plantilla de turno'}
        subtitle="Puntualidad estricta sin tolerancia: cualquier ingreso fuera de horario genera retardo."
        onClose={() => setTurnoModalOpen(false)}
      >
        <form onSubmit={handleTurnoSubmit} className="space-y-4">
          {turnoFormError && (
            <div role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
              {turnoFormError}
            </div>
          )}
          <div>
            <label htmlFor="turno-nombre" className="block text-xs font-semibold text-slate-700">
              Nombre del turno
            </label>
            <input
              id="turno-nombre"
              type="text"
              value={turnoForm.nombre}
              onChange={(e) => setTurnoForm({ ...turnoForm, nombre: e.target.value })}
              placeholder="Ej. Turno Administrativo"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
              required
            />
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label htmlFor="turno-entrada" className="block text-xs font-semibold text-slate-700">
                Hora de entrada
              </label>
              <input
                id="turno-entrada"
                type="time"
                value={turnoForm.horaEntrada}
                onChange={(e) => setTurnoForm({ ...turnoForm, horaEntrada: e.target.value })}
                className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
            <div>
              <label htmlFor="turno-salida" className="block text-xs font-semibold text-slate-700">
                Hora de salida
              </label>
              <input
                id="turno-salida"
                type="time"
                value={turnoForm.horaSalida}
                onChange={(e) => setTurnoForm({ ...turnoForm, horaSalida: e.target.value })}
                className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
          </div>

          <div>
            <span className="block text-xs font-semibold text-slate-700">Días laborables</span>
            <div className="mt-2 flex flex-wrap gap-2">
              {DAY_CHIPS.map((d) => {
                const selected = turnoForm.diasLaborables.includes(d.num);
                return (
                  <button
                    key={d.num}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => toggleTurnoDay(d.num)}
                    className={`rounded-lg border px-3 py-1.5 text-xs font-bold transition-colors ${
                      selected
                        ? 'border-navy-900 bg-navy-900 text-white'
                        : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    {d.short} · {d.label.slice(0, 3)}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setTurnoModalOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={saveTurnoMutation.isPending}
              className="rounded-xl bg-navy-900 px-4 py-2 text-xs font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
            >
              {saveTurnoMutation.isPending ? 'Guardando...' : 'Guardar turno'}
            </button>
          </div>
        </form>
      </Modal>

      {/* MODAL DÍA FESTIVO */}
      <Modal
        open={festivoModalOpen}
        title={editingFestivo ? 'Editar día festivo' : 'Registrar día festivo'}
        onClose={() => setFestivoModalOpen(false)}
      >
        <form onSubmit={handleFestivoSubmit} className="space-y-4">
          {festivoFormError && (
            <div role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
              {festivoFormError}
            </div>
          )}
          <div>
            <label htmlFor="festivo-fecha" className="block text-xs font-semibold text-slate-700">
              Fecha oficial
            </label>
            <input
              id="festivo-fecha"
              type="date"
              value={festivoForm.fecha}
              onChange={(e) => setFestivoForm({ ...festivoForm, fecha: e.target.value })}
              className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
              required
            />
          </div>
          <div>
            <label htmlFor="festivo-nombre" className="block text-xs font-semibold text-slate-700">
              Nombre del festivo
            </label>
            <input
              id="festivo-nombre"
              type="text"
              value={festivoForm.nombre}
              onChange={(e) => setFestivoForm({ ...festivoForm, nombre: e.target.value })}
              placeholder="Ej. Día de la Independencia"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
              required
            />
          </div>
          <div>
            <label htmlFor="festivo-desc" className="block text-xs font-semibold text-slate-700">
              Descripción (opcional)
            </label>
            <input
              id="festivo-desc"
              type="text"
              value={festivoForm.descripcion}
              onChange={(e) => setFestivoForm({ ...festivoForm, descripcion: e.target.value })}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setFestivoModalOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={saveFestivoMutation.isPending}
              className="rounded-xl bg-navy-900 px-4 py-2 text-xs font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
            >
              {saveFestivoMutation.isPending ? 'Guardando...' : 'Guardar festivo'}
            </button>
          </div>
        </form>
      </Modal>
    </AppShell>
  );
}

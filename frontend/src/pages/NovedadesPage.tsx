import { useEffect, useMemo, useState, type ChangeEvent, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useSearchParams } from 'react-router-dom';
import {
  Ban,
  CalendarRange,
  CheckCircle2,
  FileText,
  Info,
  Paperclip,
  Plus,
  Search,
  Settings2,
  XCircle,
} from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { StatusBadge } from '../components/StatusBadge';
import { Modal } from '../components/Modal';
import { PaginationBar } from '../components/PaginationBar';
import { EmptyState } from '../components/EmptyState';
import { useAuth } from '../auth/AuthContext';
import { novedadApi, orgApi } from '../api/endpoints';
import { ApiClientError } from '../api/client';
import { formatShortDate, formatTimestampExact, useServerClock } from '../hooks/useServerClock';
import { useToast } from '../hooks/useToast';
import type { EstadoNovedad, NovedadResponse } from '../types/api';

const MAX_FILE_BYTES = 5 * 1024 * 1024;
const ALLOWED_MIME = new Set(['application/pdf', 'image/jpeg', 'image/png']);
const ALLOWED_EXT = /\.(pdf|jpe?g|png)$/i;

function calcCalendarDays(inicio: string, fin: string): number {
  const start = new Date(`${inicio}T00:00:00`);
  const end = new Date(`${fin}T00:00:00`);
  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime()) || end < start) return 1;
  return Math.round((end.getTime() - start.getTime()) / 86_400_000) + 1;
}

export function NovedadesPage() {
  const { usuario } = useAuth();
  const clock = useServerClock(true);
  const queryClient = useQueryClient();
  const { showToast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();

  const rol = usuario?.rol ?? 'EMPLEADO';
  const isEmployee = rol === 'EMPLEADO';
  const isRrhh = rol === 'ADMIN_RRHH';
  const isAdminTi = rol === 'ADMIN_SISTEMA';
  const canResolveRole = rol === 'ADMIN_RRHH' || rol === 'SUPERVISOR';
  const canCreateRequest = !isAdminTi;

  // Filtros
  const [estadoTab, setEstadoTab] = useState<EstadoNovedad>('PENDIENTE');
  const [tipoFiltro, setTipoFiltro] = useState('');
  const [deptFiltro, setDeptFiltro] = useState('');
  const [busqueda, setBusqueda] = useState('');
  const [page, setPage] = useState(0);

  // Selección master-detail
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [comentario, setComentario] = useState('');
  const [resolucionError, setResolucionError] = useState<string | null>(null);

  // Modal Nueva Solicitud
  const [createOpen, setCreateOpen] = useState(false);
  const [formTipoId, setFormTipoId] = useState('');
  const [formFechaInicio, setFormFechaInicio] = useState(clock.isoDate);
  const [formFechaFin, setFormFechaFin] = useState(clock.isoDate);
  const [formHoraInicio, setFormHoraInicio] = useState('');
  const [formHoraFin, setFormHoraFin] = useState('');
  const [formMotivo, setFormMotivo] = useState('');
  const [formFile, setFormFile] = useState<File | null>(null);
  const [formFileError, setFormFileError] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  // Modal Configurar Tipos de Novedad (RRHH)
  const [tiposModalOpen, setTiposModalOpen] = useState(false);
  const [nuevoTipo, setNuevoTipo] = useState({
    codigo: '',
    nombre: '',
    descripcion: '',
    justificaAusencia: true,
    esRemunerada: true,
    requiereSoporte: false,
    requiereAprobacion: true,
  });
  const [tipoError, setTipoError] = useState<string | null>(null);

  // --- Queries ---
  const { data: contadores } = useQuery({
    queryKey: ['novedades', 'contadores'],
    queryFn: novedadApi.contadores,
  });

  const { data: tiposNovedad = [] } = useQuery({
    queryKey: ['tipos-novedad'],
    queryFn: () => orgApi.listarTiposNovedad(false),
  });

  const { data: departamentos = [] } = useQuery({
    queryKey: ['departamentos'],
    queryFn: orgApi.listarDepartamentos,
    enabled: !isEmployee,
  });

  const { data: novedadesPage, isLoading } = useQuery({
    queryKey: ['novedades', 'lista', estadoTab, tipoFiltro, deptFiltro, busqueda, page],
    queryFn: () =>
      novedadApi.listar({
        estado: estadoTab,
        tipoNovedadId: tipoFiltro || undefined,
        departamentoId: deptFiltro || undefined,
        q: busqueda.trim() || undefined,
        page,
        size: 20,
      }),
  });

  const items = novedadesPage?.content ?? [];
  const pageNum = novedadesPage?.page?.number ?? novedadesPage?.number ?? 0;
  const totalPages = novedadesPage?.page?.totalPages ?? novedadesPage?.totalPages ?? 1;
  const totalElements = novedadesPage?.page?.totalElements ?? novedadesPage?.totalElements ?? items.length;
  const pageSize = novedadesPage?.page?.size ?? novedadesPage?.size ?? 20;

  const selected: NovedadResponse | null = useMemo(() => {
    if (items.length === 0) return null;
    return items.find((n) => n.id === selectedId) ?? items[0];
  }, [items, selectedId]);

  useEffect(() => {
    setComentario('');
    setResolucionError(null);
  }, [selected?.id]);

  const activeTipos = useMemo(() => tiposNovedad.filter((t) => t.activo), [tiposNovedad]);
  const selectedTipoObj = useMemo(
    () => activeTipos.find((t) => String(t.id) === formTipoId) ?? null,
    [activeTipos, formTipoId]
  );

  const openCreateModal = () => {
    setFormTipoId(activeTipos[0] ? String(activeTipos[0].id) : '');
    setFormFechaInicio(clock.isoDate);
    setFormFechaFin(clock.isoDate);
    setFormHoraInicio('');
    setFormHoraFin('');
    setFormMotivo('');
    setFormFile(null);
    setFormFileError(null);
    setFormError(null);
    setCreateOpen(true);
  };

  // Abrir modal automáticamente si viene ?nueva=1 desde Portal Empleado
  useEffect(() => {
    if (searchParams.get('nueva') === '1' && canCreateRequest) {
      setFormTipoId(activeTipos[0] ? String(activeTipos[0].id) : '');
      setFormFechaInicio(clock.isoDate);
      setFormFechaFin(clock.isoDate);
      setFormHoraInicio('');
      setFormHoraFin('');
      setFormMotivo('');
      setFormFile(null);
      setFormFileError(null);
      setFormError(null);
      setCreateOpen(true);
      const next = new URLSearchParams(searchParams);
      next.delete('nueva');
      setSearchParams(next, { replace: true });
    }
  }, [searchParams, setSearchParams, canCreateRequest, activeTipos, clock.isoDate]);

  // --- Mutations ---
  const refreshNovedades = () => {
    queryClient.invalidateQueries({ queryKey: ['novedades'] });
    queryClient.invalidateQueries({ queryKey: ['asistencia'] });
  };

  const aprobarMutation = useMutation({
    mutationFn: (id: number) => novedadApi.aprobar(id, comentario.trim() || undefined),
    onSuccess: () => {
      showToast('success', 'Novedad aprobada y jornadas laborables sincronizadas como JUSTIFICADO.');
      setComentario('');
      setResolucionError(null);
      refreshNovedades();
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo aprobar la novedad.');
    },
  });

  const rechazarMutation = useMutation({
    mutationFn: (id: number) => novedadApi.rechazar(id, comentario.trim()),
    onSuccess: () => {
      showToast('info', 'Novedad rechazada con observación registrada.');
      setComentario('');
      setResolucionError(null);
      refreshNovedades();
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo rechazar la novedad.');
    },
  });

  const cancelarMutation = useMutation({
    mutationFn: (id: number) => novedadApi.cancelar(id),
    onSuccess: () => {
      showToast('info', 'Solicitud cancelada correctamente.');
      refreshNovedades();
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo cancelar la solicitud.');
    },
  });

  const crearNovedadMutation = useMutation({
    mutationFn: (fd: FormData) => novedadApi.crear(fd),
    onSuccess: (created) => {
      showToast('success', 'Solicitud de novedad radicada correctamente.');
      setCreateOpen(false);
      setEstadoTab(created.estado);
      setSelectedId(created.id);
      refreshNovedades();
    },
    onError: (err) => {
      setFormError(err instanceof ApiClientError ? err.message : 'No se pudo radicar la solicitud.');
    },
  });

  const crearTipoMutation = useMutation({
    mutationFn: () =>
      orgApi.crearTipoNovedad({
        codigo: nuevoTipo.codigo.trim().toUpperCase(),
        nombre: nuevoTipo.nombre.trim(),
        descripcion: nuevoTipo.descripcion.trim() || undefined,
        justificaAusencia: nuevoTipo.justificaAusencia,
        esRemunerada: nuevoTipo.esRemunerada,
        requiereSoporte: nuevoTipo.requiereSoporte,
        requiereAprobacion: nuevoTipo.requiereAprobacion,
      }),
    onSuccess: () => {
      showToast('success', 'Tipo de novedad creado.');
      setNuevoTipo({
        codigo: '',
        nombre: '',
        descripcion: '',
        justificaAusencia: true,
        esRemunerada: true,
        requiereSoporte: false,
        requiereAprobacion: true,
      });
      setTipoError(null);
      queryClient.invalidateQueries({ queryKey: ['tipos-novedad'] });
    },
    onError: (err) => {
      setTipoError(err instanceof ApiClientError ? err.message : 'No se pudo crear el tipo de novedad.');
    },
  });

  const inactivarTipoMutation = useMutation({
    mutationFn: (id: number) => orgApi.inactivarTipoNovedad(id),
    onSuccess: () => {
      showToast('success', 'Tipo de novedad inactivado.');
      queryClient.invalidateQueries({ queryKey: ['tipos-novedad'] });
    },
    onError: (err) => {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo inactivar el tipo.');
    },
  });

  // --- Handlers ---
  const handleRechazar = () => {
    if (!selected) return;
    if (!comentario.trim()) {
      setResolucionError('El comentario de resolución es obligatorio al rechazar.');
      return;
    }
    setResolucionError(null);
    rechazarMutation.mutate(selected.id);
  };

  const handleAprobar = () => {
    if (!selected) return;
    setResolucionError(null);
    aprobarMutation.mutate(selected.id);
  };

  const handleFileChange = (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0] ?? null;
    setFormFileError(null);
    if (!file) {
      setFormFile(null);
      return;
    }
    const validExt = ALLOWED_EXT.test(file.name);
    const validMime = file.type ? ALLOWED_MIME.has(file.type) : validExt;
    if (!validExt || !validMime) {
      setFormFile(null);
      setFormFileError('Solo se permiten archivos PDF, JPG o PNG.');
      return;
    }
    if (file.size > MAX_FILE_BYTES) {
      setFormFile(null);
      setFormFileError('El archivo supera el tamaño máximo permitido de 5 MB.');
      return;
    }
    setFormFile(file);
  };

  const handleCreateSubmit = (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);
    if (!formTipoId) {
      setFormError('Seleccione el tipo de novedad.');
      return;
    }
    if (!formFechaInicio || !formFechaFin || formFechaFin < formFechaInicio) {
      setFormError('La fecha de fin debe ser igual o posterior a la fecha de inicio.');
      return;
    }
    if ((formHoraInicio && !formHoraFin) || (!formHoraInicio && formHoraFin)) {
      setFormError('Si especifica permiso parcial por horas, indique hora de inicio y hora de fin.');
      return;
    }
    if (formHoraInicio && formHoraFin && formHoraFin <= formHoraInicio) {
      setFormError('La hora de fin debe ser posterior a la hora de inicio.');
      return;
    }
    if (formMotivo.trim().length < 5) {
      setFormError('Describa el motivo con al menos 5 caracteres.');
      return;
    }
    if (formFileError) {
      setFormError(formFileError);
      return;
    }
    if (selectedTipoObj?.requiereSoporte && !formFile) {
      setFormError('Este tipo de novedad exige adjuntar un soporte documental (PDF, JPG o PNG).');
      return;
    }

    const fd = new FormData();
    fd.append('tipoNovedadId', formTipoId);
    fd.append('fechaInicio', formFechaInicio);
    fd.append('fechaFin', formFechaFin);
    if (formHoraInicio) fd.append('horaInicio', formHoraInicio.length === 5 ? `${formHoraInicio}:00` : formHoraInicio);
    if (formHoraFin) fd.append('horaFin', formHoraFin.length === 5 ? `${formHoraFin}:00` : formHoraFin);
    fd.append('motivo', formMotivo.trim());
    if (formFile) {
      fd.append('soporte', formFile);
    }
    crearNovedadMutation.mutate(fd);
  };

  const handleVerSoporte = async (n: NovedadResponse) => {
    try {
      await novedadApi.verSoporte(n.id, n.nombreSoporte);
    } catch (err) {
      showToast('error', err instanceof ApiClientError ? err.message : 'No se pudo abrir el soporte documental.');
    }
  };

  const statusTabs: Array<{ key: EstadoNovedad; label: string; count: number }> = [
    { key: 'PENDIENTE', label: 'Pendientes', count: contadores?.pendientes ?? 0 },
    { key: 'APROBADA', label: 'Aprobadas', count: contadores?.aprobadas ?? 0 },
    { key: 'RECHAZADA', label: 'Rechazadas', count: contadores?.rechazadas ?? 0 },
    { key: 'CANCELADA', label: 'Canceladas', count: contadores?.canceladas ?? 0 },
  ];

  return (
    <AppShell
      title={isEmployee ? 'Mis Novedades y Permisos' : 'Gestión de Novedades'}
      actions={
        <div className="flex flex-wrap items-center gap-2">
          {isRrhh && (
            <button
              type="button"
              onClick={() => setTiposModalOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Settings2 className="h-3.5 w-3.5" />
              Configurar Tipos
            </button>
          )}
          {canCreateRequest && (
            <button
              type="button"
              onClick={openCreateModal}
              className="inline-flex items-center gap-1.5 rounded-lg bg-navy-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-navy-800"
            >
              <Plus className="h-3.5 w-3.5" />
              Nueva Solicitud
            </button>
          )}
        </div>
      }
    >
      {/* Pestañas por estado + filtros */}
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <div role="tablist" aria-label="Estados de novedad" className="flex flex-wrap items-center gap-1.5">
          {statusTabs.map((tab) => {
            const active = estadoTab === tab.key;
            return (
              <button
                key={tab.key}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => {
                  setEstadoTab(tab.key);
                  setPage(0);
                }}
                className={`inline-flex items-center gap-2 rounded-xl px-3.5 py-2 text-xs font-semibold transition-colors ${
                  active
                    ? 'bg-navy-900 text-white shadow-xs'
                    : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50 hover:text-slate-900'
                }`}
              >
                <span>{tab.label}</span>
                <span
                  className={`tabular-nums rounded-full px-1.5 py-0.5 text-[11px] font-bold ${
                    active ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-700'
                  }`}
                >
                  {tab.count}
                </span>
              </button>
            );
          })}
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <div className="relative">
            <Search className="pointer-events-none absolute top-1/2 left-2.5 h-3.5 w-3.5 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={busqueda}
              onChange={(e) => {
                setBusqueda(e.target.value);
                setPage(0);
              }}
              placeholder="Buscar colaborador o motivo..."
              aria-label="Buscar novedad"
              className="w-56 rounded-xl border border-slate-200 bg-white py-1.5 pr-3 pl-8 text-xs text-slate-800 focus:border-navy-600 focus:outline-none"
            />
          </div>
          <select
            value={tipoFiltro}
            onChange={(e) => {
              setTipoFiltro(e.target.value);
              setPage(0);
            }}
            aria-label="Filtrar por tipo de novedad"
            className="rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700"
          >
            <option value="">Todos los tipos</option>
            {tiposNovedad.map((t) => (
              <option key={t.id} value={t.id}>
                {t.nombre}
              </option>
            ))}
          </select>
          {!isEmployee && (
            <select
              value={deptFiltro}
              onChange={(e) => {
                setDeptFiltro(e.target.value);
                setPage(0);
              }}
              aria-label="Filtrar por departamento"
              className="rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700"
            >
              <option value="">Todos los departamentos</option>
              {departamentos.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.nombre}
                </option>
              ))}
            </select>
          )}
        </div>
      </div>

      {/* Master-detail 2 columnas */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
        {/* Bandeja izquierda */}
        <section className="flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs lg:col-span-5">
          <div className="border-b border-slate-200 bg-slate-50/70 px-4 py-3 text-xs font-bold text-slate-600">
            Solicitudes ({totalElements})
          </div>

          {isLoading ? (
            <div className="p-8 text-center text-sm text-slate-500">Cargando solicitudes...</div>
          ) : items.length === 0 ? (
            <div className="p-5">
              <EmptyState
                title="Bandeja vacía"
                description="No hay novedades registradas con los filtros seleccionados."
              />
            </div>
          ) : (
            <>
              <ul className="divide-y divide-slate-100">
                {items.map((n) => {
                  const isActive = selected?.id === n.id;
                  const dias = calcCalendarDays(n.fechaInicio, n.fechaFin);
                  return (
                    <li key={n.id}>
                      <button
                        type="button"
                        onClick={() => setSelectedId(n.id)}
                        className={`w-full px-4 py-3.5 text-left transition-colors ${
                          isActive ? 'bg-blue-50/80' : 'hover:bg-slate-50'
                        }`}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="min-w-0">
                            <div className="truncate text-sm font-bold text-slate-900">{n.empleadoNombre}</div>
                            <div className="text-[11px] font-medium text-slate-500">
                              {n.codigoEmpleado} · {n.departamentoNombre}
                            </div>
                          </div>
                          <StatusBadge status={n.estado} />
                        </div>

                        <div className="mt-2 flex flex-wrap items-center gap-2 text-xs">
                          <span className="rounded-md bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
                            {n.tipoNovedadNombre}
                          </span>
                          <span className="tabular-nums text-slate-500">
                            {formatShortDate(n.fechaInicio)}
                            {n.fechaFin !== n.fechaInicio ? ` – ${formatShortDate(n.fechaFin)}` : ''} ({dias}{' '}
                            {dias === 1 ? 'día' : 'días'})
                          </span>
                          {n.tieneSoporte && (
                            <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-navy-700">
                              <Paperclip className="h-3 w-3" />
                              Soporte
                            </span>
                          )}
                        </div>
                      </button>
                    </li>
                  );
                })}
              </ul>
              <PaginationBar
                page={pageNum}
                totalPages={totalPages}
                totalElements={totalElements}
                size={pageSize}
                onPageChange={setPage}
              />
            </>
          )}
        </section>

        {/* Detalle derecho */}
        <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs lg:col-span-7">
          {!selected ? (
            <EmptyState
              title="Selecciona una solicitud"
              description="Haz clic en una novedad de la bandeja izquierda para revisar su detalle, soporte y resolverla."
            />
          ) : (
            <div className="space-y-5">
              {/* Cabecera detalle */}
              <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-200 pb-4">
                <div>
                  <h2 className="text-lg font-extrabold text-slate-900">{selected.empleadoNombre}</h2>
                  <p className="mt-0.5 text-xs text-slate-500">
                    {selected.codigoEmpleado} · {selected.departamentoNombre} · Solicitud #{selected.id}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={selected.estado} />
                  {selected.estado === 'PENDIENTE' &&
                    selected.solicitanteUsuarioId !== null &&
                    selected.solicitanteUsuarioId === usuario?.id && (
                      <button
                        type="button"
                        onClick={() => cancelarMutation.mutate(selected.id)}
                        disabled={cancelarMutation.isPending}
                        className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-semibold text-slate-600 hover:bg-slate-100"
                      >
                        <Ban className="h-3.5 w-3.5" />
                        Cancelar solicitud
                      </button>
                    )}
                </div>
              </div>

              {/* Tipo y reglas */}
              <div className="flex flex-wrap items-center gap-2">
                <span className="rounded-lg bg-navy-900 px-3 py-1 text-xs font-bold text-white">
                  {selected.tipoNovedadNombre}
                </span>
                <span className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-semibold text-slate-700">
                  {selected.justificaAusencia ? 'Justifica ausencia' : 'No justifica ausencia'}
                </span>
                <span className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-semibold text-slate-700">
                  {selected.esRemunerada ? 'Remunerada' : 'No remunerada'}
                </span>
              </div>

              {/* Fechas */}
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5">
                  <div className="flex items-center gap-1.5 text-[11px] font-semibold text-slate-500 uppercase">
                    <CalendarRange className="h-3.5 w-3.5" />
                    Rango de fechas
                  </div>
                  <div className="tabular-nums mt-1 text-sm font-bold text-slate-900">
                    {formatShortDate(selected.fechaInicio)} – {formatShortDate(selected.fechaFin)}
                  </div>
                  <div className="mt-0.5 text-xs text-slate-500">
                    {calcCalendarDays(selected.fechaInicio, selected.fechaFin)} día(s) calendario
                    {selected.horaInicio && selected.horaFin
                      ? ` · Parcial ${selected.horaInicio.slice(0, 5)} – ${selected.horaFin.slice(0, 5)}`
                      : ''}
                  </div>
                </div>

                {/* Soporte documental */}
                <div className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5">
                  <div className="flex items-center gap-1.5 text-[11px] font-semibold text-slate-500 uppercase">
                    <FileText className="h-3.5 w-3.5" />
                    Soporte documental
                  </div>
                  {selected.tieneSoporte ? (
                    <div className="mt-1.5 flex items-center justify-between gap-2">
                      <span className="truncate text-xs font-semibold text-slate-800">
                        {selected.nombreSoporte ?? 'Documento adjunto'}
                      </span>
                      <button
                        type="button"
                        onClick={() => handleVerSoporte(selected)}
                        className="shrink-0 rounded-lg border border-navy-700 bg-white px-2.5 py-1 text-xs font-semibold text-navy-800 hover:bg-blue-50"
                      >
                        Ver archivo
                      </button>
                    </div>
                  ) : (
                    <div className="mt-1 text-xs text-slate-500">Sin archivo adjunto.</div>
                  )}
                </div>
              </div>

              {/* Motivo */}
              <div>
                <h3 className="text-xs font-bold tracking-wide text-slate-500 uppercase">
                  Motivo de la solicitud
                </h3>
                <p className="mt-1.5 rounded-xl border border-slate-200 bg-white p-3.5 text-sm leading-relaxed text-slate-800">
                  {selected.motivo}
                </p>
              </div>

              {/* Resolución existente */}
              {selected.estado !== 'PENDIENTE' && (
                <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs text-slate-700">
                  <div className="font-bold text-slate-900">Resolución registrada</div>
                  <div className="mt-1 space-y-1">
                    <div>
                      <strong>Responsable:</strong> {selected.aprobadorEmail ?? 'Sistema / Solicitante'}
                    </div>
                    {selected.fechaResolucion && (
                      <div className="tabular-nums">
                        <strong>Fecha:</strong> {formatTimestampExact(selected.fechaResolucion)}
                      </div>
                    )}
                    {selected.comentarioResolucion && (
                      <div>
                        <strong>Observación:</strong> {selected.comentarioResolucion}
                      </div>
                    )}
                  </div>
                </div>
              )}

              {/* Panel de aprobación / rechazo */}
              {selected.estado === 'PENDIENTE' && canResolveRole && (
                rol === 'SUPERVISOR' &&
                selected.solicitanteUsuarioId !== null &&
                selected.solicitanteUsuarioId === usuario?.id ? (
                  <div className="flex items-start gap-2.5 rounded-xl border border-amber-200 bg-amber-50/80 p-3.5 text-xs text-amber-900">
                    <Info className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
                    <span>
                      Por segregación de funciones, un supervisor no puede aprobar ni rechazar su propia solicitud. Esta
                      novedad debe ser resuelta por Administración de RR.HH.
                    </span>
                  </div>
                ) : (
                  <div className="space-y-4 border-t border-slate-200 pt-5">
                    <div className="flex items-start gap-2.5 rounded-xl border border-blue-200 bg-blue-50/80 p-3.5 text-xs text-navy-900">
                      <Info className="mt-0.5 h-4 w-4 shrink-0 text-navy-700" />
                      <span>
                        {selected.justificaAusencia ? (
                          <>
                            Al aprobar, las jornadas laborables no festivas del rango se marcarán automáticamente como{' '}
                            <strong>JUSTIFICADO</strong> en el control de asistencia.
                          </>
                        ) : (
                          <>
                            Este tipo de novedad quedará registrado en el historial sin modificar ausencias a estado
                            JUSTIFICADO.
                          </>
                        )}
                      </span>
                    </div>

                    <div>
                      <label htmlFor="resolucion-comentario" className="block text-xs font-semibold text-slate-700">
                        Comentario de resolución (obligatorio al rechazar)
                      </label>
                      <textarea
                        id="resolucion-comentario"
                        rows={3}
                        value={comentario}
                        onChange={(e) => {
                          setComentario(e.target.value);
                          if (resolucionError) setResolucionError(null);
                        }}
                        placeholder="Indique observaciones de aprobación o el motivo detallado del rechazo..."
                        className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 focus:border-navy-600 focus:outline-none"
                      />
                      {resolucionError && (
                        <p role="alert" className="mt-1.5 text-xs font-semibold text-red-600">
                          {resolucionError}
                        </p>
                      )}
                    </div>

                    <div className="flex flex-wrap items-center justify-end gap-2.5">
                      <button
                        type="button"
                        onClick={handleRechazar}
                        disabled={rechazarMutation.isPending || aprobarMutation.isPending}
                        className="inline-flex items-center gap-1.5 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs font-bold text-red-700 hover:bg-red-100 disabled:opacity-50"
                      >
                        <XCircle className="h-4 w-4" />
                        {rechazarMutation.isPending ? 'Rechazando...' : 'Rechazar'}
                      </button>
                      <button
                        type="button"
                        onClick={handleAprobar}
                        disabled={aprobarMutation.isPending || rechazarMutation.isPending}
                        className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2.5 text-xs font-bold text-white hover:bg-emerald-700 disabled:opacity-50"
                      >
                        <CheckCircle2 className="h-4 w-4" />
                        {aprobarMutation.isPending ? 'Aprobando...' : 'Aprobar novedad'}
                      </button>
                    </div>
                  </div>
                )
              )}
            </div>
          )}
        </section>
      </div>

      {/* MODAL NUEVA SOLICITUD */}
      <Modal
        open={createOpen}
        title="Nueva solicitud de novedad"
        subtitle="Radica permisos, incapacidades o licencias con soporte documental opcional u obligatorio."
        onClose={() => setCreateOpen(false)}
        maxWidthClass="max-w-xl"
      >
        <form onSubmit={handleCreateSubmit} className="space-y-4">
          {formError && (
            <div role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
              {formError}
            </div>
          )}

          <div>
            <label htmlFor="nov-tipo" className="block text-xs font-semibold text-slate-700">
              Tipo de novedad
            </label>
            <select
              id="nov-tipo"
              value={formTipoId}
              onChange={(e) => setFormTipoId(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
              required
            >
              <option value="">Seleccione...</option>
              {activeTipos.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.nombre} {t.requiereSoporte ? '(Soporte obligatorio)' : ''}
                </option>
              ))}
            </select>
            {selectedTipoObj && (
              <div className="mt-2 flex flex-wrap gap-1.5 text-[11px]">
                <span className="rounded-md bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
                  {selectedTipoObj.justificaAusencia ? 'Justifica ausencia' : 'No justifica ausencia'}
                </span>
                <span className="rounded-md bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
                  {selectedTipoObj.esRemunerada ? 'Remunerada' : 'No remunerada'}
                </span>
                {selectedTipoObj.requiereSoporte && (
                  <span className="rounded-md bg-amber-50 px-2 py-0.5 font-semibold text-amber-800">
                    Soporte obligatorio
                  </span>
                )}
              </div>
            )}
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label htmlFor="nov-inicio" className="block text-xs font-semibold text-slate-700">
                Fecha inicio
              </label>
              <input
                id="nov-inicio"
                type="date"
                value={formFechaInicio}
                onChange={(e) => setFormFechaInicio(e.target.value)}
                className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
            <div>
              <label htmlFor="nov-fin" className="block text-xs font-semibold text-slate-700">
                Fecha fin
              </label>
              <input
                id="nov-fin"
                type="date"
                value={formFechaFin}
                onChange={(e) => setFormFechaFin(e.target.value)}
                min={formFechaInicio}
                className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
                required
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label htmlFor="nov-hora-inicio" className="block text-xs font-semibold text-slate-700">
                Hora inicio (opcional, permiso parcial)
              </label>
              <input
                id="nov-hora-inicio"
                type="time"
                value={formHoraInicio}
                onChange={(e) => setFormHoraInicio(e.target.value)}
                className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
              />
            </div>
            <div>
              <label htmlFor="nov-hora-fin" className="block text-xs font-semibold text-slate-700">
                Hora fin (opcional)
              </label>
              <input
                id="nov-hora-fin"
                type="time"
                value={formHoraFin}
                onChange={(e) => setFormHoraFin(e.target.value)}
                className="tabular-nums mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
              />
            </div>
          </div>

          <div>
            <label htmlFor="nov-motivo" className="block text-xs font-semibold text-slate-700">
              Motivo / justificación
            </label>
            <textarea
              id="nov-motivo"
              rows={3}
              value={formMotivo}
              onChange={(e) => setFormMotivo(e.target.value)}
              placeholder="Describa el motivo de la solicitud..."
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900"
              required
            />
          </div>

          <div>
            <label htmlFor="nov-soporte" className="block text-xs font-semibold text-slate-700">
              Soporte documental (PDF, JPG o PNG, máx. 5 MB)
            </label>
            <input
              id="nov-soporte"
              type="file"
              accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
              onChange={handleFileChange}
              className="mt-1.5 block w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs text-slate-700 file:mr-3 file:rounded-lg file:border-0 file:bg-navy-900 file:px-3 file:py-1.5 file:text-xs file:font-semibold file:text-white hover:file:bg-navy-800"
            />
            {formFile && !formFileError && (
              <p className="mt-1 text-xs text-emerald-700">
                Archivo listo: {formFile.name} ({(formFile.size / 1024).toFixed(0)} KB)
              </p>
            )}
            {formFileError && (
              <p role="alert" className="mt-1.5 text-xs font-semibold text-red-600">
                {formFileError}
              </p>
            )}
          </div>

          <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
            <button
              type="button"
              onClick={() => setCreateOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={crearNovedadMutation.isPending}
              className="rounded-xl bg-navy-900 px-4 py-2 text-xs font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
            >
              {crearNovedadMutation.isPending ? 'Radicando...' : 'Enviar solicitud'}
            </button>
          </div>
        </form>
      </Modal>

      {/* MODAL CONFIGURAR TIPOS DE NOVEDAD (RRHH) */}
      <Modal
        open={tiposModalOpen}
        title="Catálogo de Tipos de Novedad"
        subtitle="Configura las reglas de justificación, remuneración y obligatoriedad de soporte."
        onClose={() => setTiposModalOpen(false)}
        maxWidthClass="max-w-2xl"
      >
        <div className="space-y-5">
          <div className="max-h-56 overflow-y-auto rounded-xl border border-slate-200">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-500 uppercase">
                <tr>
                  <th className="px-3 py-2">Código / Nombre</th>
                  <th className="px-3 py-2">Reglas</th>
                  <th className="px-3 py-2">Estado</th>
                  <th className="px-3 py-2 text-right">Acción</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {tiposNovedad.map((t) => (
                  <tr key={t.id}>
                    <td className="px-3 py-2.5">
                      <div className="font-bold text-slate-900">{t.nombre}</div>
                      <div className="text-[11px] text-slate-500">{t.codigo}</div>
                    </td>
                    <td className="px-3 py-2.5 text-[11px] text-slate-600">
                      {[
                        t.justificaAusencia ? 'Justifica' : 'No justifica',
                        t.esRemunerada ? 'Remunerada' : 'No rem.',
                        t.requiereSoporte ? 'Soporte req.' : 'Soporte opc.',
                      ].join(' · ')}
                    </td>
                    <td className="px-3 py-2.5">
                      <StatusBadge status={t.activo ? 'ACTIVO' : 'INACTIVO'} />
                    </td>
                    <td className="px-3 py-2.5 text-right">
                      {t.activo && (
                        <button
                          type="button"
                          onClick={() => inactivarTipoMutation.mutate(t.id)}
                          className="rounded-md border border-red-200 px-2 py-1 text-[11px] font-semibold text-red-600 hover:bg-red-50"
                        >
                          Inactivar
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!nuevoTipo.codigo.trim() || !nuevoTipo.nombre.trim()) {
                setTipoError('Código y nombre son obligatorios.');
                return;
              }
              setTipoError(null);
              crearTipoMutation.mutate();
            }}
            className="space-y-3 rounded-xl border border-slate-200 bg-slate-50/70 p-4"
          >
            <h3 className="text-xs font-bold text-slate-900">Agregar nuevo tipo</h3>
            {tipoError && (
              <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
                {tipoError}
              </div>
            )}
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <input
                type="text"
                value={nuevoTipo.codigo}
                onChange={(e) => setNuevoTipo({ ...nuevoTipo, codigo: e.target.value })}
                placeholder="Código (ej. LICENCIA_PATERNIDAD)"
                className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs uppercase"
              />
              <input
                type="text"
                value={nuevoTipo.nombre}
                onChange={(e) => setNuevoTipo({ ...nuevoTipo, nombre: e.target.value })}
                placeholder="Nombre visible"
                className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs"
              />
            </div>
            <div className="flex flex-wrap gap-4 text-xs text-slate-700">
              <label className="inline-flex items-center gap-1.5">
                <input
                  type="checkbox"
                  checked={nuevoTipo.justificaAusencia}
                  onChange={(e) => setNuevoTipo({ ...nuevoTipo, justificaAusencia: e.target.checked })}
                />
                Justifica ausencia
              </label>
              <label className="inline-flex items-center gap-1.5">
                <input
                  type="checkbox"
                  checked={nuevoTipo.esRemunerada}
                  onChange={(e) => setNuevoTipo({ ...nuevoTipo, esRemunerada: e.target.checked })}
                />
                Remunerada
              </label>
              <label className="inline-flex items-center gap-1.5">
                <input
                  type="checkbox"
                  checked={nuevoTipo.requiereSoporte}
                  onChange={(e) => setNuevoTipo({ ...nuevoTipo, requiereSoporte: e.target.checked })}
                />
                Soporte obligatorio
              </label>
            </div>
            <div className="flex justify-end">
              <button
                type="submit"
                disabled={crearTipoMutation.isPending}
                className="rounded-xl bg-navy-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
              >
                Crear tipo
              </button>
            </div>
          </form>
        </div>
      </Modal>
    </AppShell>
  );
}

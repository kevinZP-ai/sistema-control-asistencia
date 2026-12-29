import { apiDownload, apiRequest, buildQuery } from './client';
import type {
  AsistenciaDiariaResponse,
  AuditoriaResponse,
  CierreDiarioResponse,
  ContadoresNovedadResponse,
  DepartamentoResponse,
  DiaFestivoResponse,
  EmpleadoResponse,
  EmpleadoTurnoResponse,
  EstadoAsistencia,
  EstadoEmpleado,
  EstadoNovedad,
  HoraOficialResponse,
  LoginResponse,
  MarcacionResponse,
  MiResumenAsistenciaResponse,
  NovedadResponse,
  PanelDiarioResponse,
  ReporteAnalisisResponse,
  ReporteHistorialItem,
  ResumenIaResponse,
  RolUsuario,
  SpringPage,
  TipoMarcacion,
  TipoNovedadResponse,
  TipoReporte,
  TurnoResponse,
  UsuarioMe,
} from '../types/api';

export const authApi = {
  login: (email: string, password: string) =>
    apiRequest<LoginResponse>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
      skipAuthRedirect: true,
    }),
  me: () => apiRequest<UsuarioMe>('/api/v1/auth/me'),
};

export const sistemaApi = {
  horaOficial: () => apiRequest<HoraOficialResponse>('/api/v1/sistema/hora-oficial'),
};

export const asistenciaApi = {
  registrarMarcacion: (tipo: TipoMarcacion, origen = 'WEB') =>
    apiRequest<MarcacionResponse>('/api/v1/marcaciones', {
      method: 'POST',
      body: JSON.stringify({ tipo, origen }),
    }),
  registrarAjuste: (payload: {
    empleadoId: number;
    fecha: string;
    tipo: TipoMarcacion;
    fechaHoraRegistro: string;
    motivoAjuste: string;
    marcacionCorregidaId?: number | null;
  }) =>
    apiRequest<AsistenciaDiariaResponse>('/api/v1/marcaciones/ajustes', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  miResumen: () => apiRequest<MiResumenAsistenciaResponse>('/api/v1/asistencia/mi-resumen'),
  miHistorial: (params: { desde?: string; hasta?: string; page?: number; size?: number }) =>
    apiRequest<SpringPage<AsistenciaDiariaResponse>>(
      `/api/v1/asistencia/mi-historial${buildQuery(params)}`
    ),
  panelDiario: (params: {
    fecha?: string;
    departamentoId?: number | string;
    estado?: EstadoAsistencia | '';
    q?: string;
  }) => apiRequest<PanelDiarioResponse>(`/api/v1/asistencia/panel-diario${buildQuery(params)}`),
  marcacionesDeJornada: (asistenciaId: number) =>
    apiRequest<MarcacionResponse[]>(`/api/v1/asistencia/${asistenciaId}/marcaciones`),
  ejecutarCierreDiario: (fecha?: string) =>
    apiRequest<CierreDiarioResponse>(`/api/v1/asistencia/cierre-diario${buildQuery({ fecha })}`, {
      method: 'POST',
    }),
};

export const orgApi = {
  listarDepartamentos: () => apiRequest<DepartamentoResponse[]>('/api/v1/departamentos'),
  crearDepartamento: (payload: {
    codigo: string;
    nombre: string;
    descripcion?: string;
    supervisorId?: number | null;
  }) =>
    apiRequest<DepartamentoResponse>('/api/v1/departamentos', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  actualizarDepartamento: (
    id: number,
    payload: { codigo: string; nombre: string; descripcion?: string; supervisorId?: number | null }
  ) =>
    apiRequest<DepartamentoResponse>(`/api/v1/departamentos/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  asignarSupervisor: (id: number, supervisorId: number | null) =>
    apiRequest<DepartamentoResponse>(`/api/v1/departamentos/${id}/supervisor`, {
      method: 'PATCH',
      body: JSON.stringify({ supervisorId }),
    }),
  inactivarDepartamento: (id: number) =>
    apiRequest<DepartamentoResponse>(`/api/v1/departamentos/${id}/inactivar`, {
      method: 'PATCH',
    }),

  listarEmpleados: (params: {
    q?: string;
    departamentoId?: number | string;
    estado?: EstadoEmpleado | '';
    page?: number;
    size?: number;
  }) => apiRequest<SpringPage<EmpleadoResponse>>(`/api/v1/empleados${buildQuery(params)}`),
  crearEmpleado: (payload: {
    departamentoId: number;
    codigoEmpleado: string;
    documentoIdentidad: string;
    nombres: string;
    apellidos: string;
    cargo: string;
    telefono?: string;
    fechaIngreso: string;
    email: string;
    password: string;
    rol: RolUsuario;
  }) =>
    apiRequest<EmpleadoResponse>('/api/v1/empleados', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  actualizarEmpleado: (
    id: number,
    payload: {
      departamentoId: number;
      codigoEmpleado: string;
      documentoIdentidad: string;
      nombres: string;
      apellidos: string;
      cargo: string;
      telefono?: string;
      fechaIngreso: string;
    }
  ) =>
    apiRequest<EmpleadoResponse>(`/api/v1/empleados/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  inactivarEmpleado: (id: number, fechaRetiro: string) =>
    apiRequest<EmpleadoResponse>(`/api/v1/empleados/${id}/inactivar`, {
      method: 'PATCH',
      body: JSON.stringify({ fechaRetiro }),
    }),

  listarTurnos: (soloActivos = false) =>
    apiRequest<TurnoResponse[]>(`/api/v1/turnos${buildQuery({ soloActivos })}`),
  crearTurno: (payload: {
    nombre: string;
    horaEntrada: string;
    horaSalida: string;
    diasLaborables: number[];
  }) =>
    apiRequest<TurnoResponse>('/api/v1/turnos', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  actualizarTurno: (
    id: number,
    payload: { nombre: string; horaEntrada: string; horaSalida: string; diasLaborables: number[] }
  ) =>
    apiRequest<TurnoResponse>(`/api/v1/turnos/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  inactivarTurno: (id: number) =>
    apiRequest<TurnoResponse>(`/api/v1/turnos/${id}/inactivar`, { method: 'PATCH' }),
  historialTurnosEmpleado: (empleadoId: number) =>
    apiRequest<EmpleadoTurnoResponse[]>(`/api/v1/empleados/${empleadoId}/turnos`),
  asignarTurnoEmpleado: (
    empleadoId: number,
    payload: { turnoId: number; fechaInicio: string; fechaFin?: string | null }
  ) =>
    apiRequest<EmpleadoTurnoResponse>(`/api/v1/empleados/${empleadoId}/turnos`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  listarFestivos: (params: { anio?: number; soloActivos?: boolean } = {}) =>
    apiRequest<DiaFestivoResponse[]>(`/api/v1/dias-festivos${buildQuery(params)}`),
  crearFestivo: (payload: { fecha: string; nombre: string; descripcion?: string }) =>
    apiRequest<DiaFestivoResponse>('/api/v1/dias-festivos', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  actualizarFestivo: (id: number, payload: { fecha: string; nombre: string; descripcion?: string }) =>
    apiRequest<DiaFestivoResponse>(`/api/v1/dias-festivos/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  inactivarFestivo: (id: number) =>
    apiRequest<DiaFestivoResponse>(`/api/v1/dias-festivos/${id}/inactivar`, { method: 'PATCH' }),

  listarTiposNovedad: (soloActivos = false) =>
    apiRequest<TipoNovedadResponse[]>(`/api/v1/tipos-novedad${buildQuery({ soloActivos })}`),
  crearTipoNovedad: (payload: {
    codigo: string;
    nombre: string;
    descripcion?: string;
    justificaAusencia: boolean;
    esRemunerada: boolean;
    requiereSoporte: boolean;
    requiereAprobacion: boolean;
  }) =>
    apiRequest<TipoNovedadResponse>('/api/v1/tipos-novedad', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  inactivarTipoNovedad: (id: number) =>
    apiRequest<TipoNovedadResponse>(`/api/v1/tipos-novedad/${id}/inactivar`, { method: 'PATCH' }),
};

export const novedadApi = {
  listar: (params: {
    estado?: EstadoNovedad | '';
    tipoNovedadId?: number | string;
    departamentoId?: number | string;
    q?: string;
    page?: number;
    size?: number;
  }) => apiRequest<SpringPage<NovedadResponse>>(`/api/v1/novedades${buildQuery(params)}`),
  contadores: () => apiRequest<ContadoresNovedadResponse>('/api/v1/novedades/contadores'),
  crear: (formData: FormData) =>
    apiRequest<NovedadResponse>('/api/v1/novedades', {
      method: 'POST',
      body: formData,
    }),
  aprobar: (id: number, comentarioResolucion?: string) =>
    apiRequest<NovedadResponse>(`/api/v1/novedades/${id}/aprobar`, {
      method: 'PATCH',
      body: JSON.stringify({ comentarioResolucion: comentarioResolucion || null }),
    }),
  rechazar: (id: number, comentarioResolucion: string) =>
    apiRequest<NovedadResponse>(`/api/v1/novedades/${id}/rechazar`, {
      method: 'PATCH',
      body: JSON.stringify({ comentarioResolucion }),
    }),
  cancelar: (id: number) =>
    apiRequest<NovedadResponse>(`/api/v1/novedades/${id}/cancelar`, {
      method: 'PATCH',
    }),
  verSoporte: (id: number, filename?: string | null) =>
    apiDownload(`/api/v1/novedades/${id}/soporte`, filename || `soporte-novedad-${id}.pdf`, true),
};

export const reporteApi = {
  analizar: (params: {
    desde?: string;
    hasta?: string;
    departamentoId?: number | string;
    empleadoId?: number | string;
    tipoReporte?: TipoReporte;
    estado?: EstadoAsistencia | '';
    page?: number;
    size?: number;
  }) => apiRequest<ReporteAnalisisResponse>(`/api/v1/reportes/analisis${buildQuery(params)}`),
  exportarCsv: (params: {
    desde?: string;
    hasta?: string;
    departamentoId?: number | string;
    empleadoId?: number | string;
    tipoReporte?: TipoReporte;
    estado?: EstadoAsistencia | '';
  }) => apiDownload(`/api/v1/reportes/exportar/csv${buildQuery(params)}`, 'reporte-asistencia.csv'),
  exportarPdf: (params: {
    desde?: string;
    hasta?: string;
    departamentoId?: number | string;
    empleadoId?: number | string;
    tipoReporte?: TipoReporte;
    estado?: EstadoAsistencia | '';
  }) => apiDownload(`/api/v1/reportes/exportar/pdf${buildQuery(params)}`, 'reporte-asistencia.pdf'),
  generarResumenIa: (payload: {
    desde?: string;
    hasta?: string;
    departamentoId?: number | null;
    empleadoId?: number | null;
    tipoReporte?: TipoReporte;
    promptUsuario?: string;
  }) =>
    apiRequest<ResumenIaResponse>('/api/v1/reportes/resumen-ia', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  historial: (params: { page?: number; size?: number } = {}) =>
    apiRequest<SpringPage<ReporteHistorialItem>>(`/api/v1/reportes/historial${buildQuery(params)}`),
};

export const auditoriaApi = {
  listar: (params: { entidad?: string; page?: number; size?: number }) =>
    apiRequest<SpringPage<AuditoriaResponse>>(`/api/v1/auditoria${buildQuery(params)}`),
};

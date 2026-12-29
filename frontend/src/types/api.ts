export type RolUsuario = 'EMPLEADO' | 'SUPERVISOR' | 'ADMIN_RRHH' | 'ADMIN_SISTEMA';
export type EstadoEmpleado = 'ACTIVO' | 'INACTIVO' | 'SUSPENDIDO';
export type TipoMarcacion = 'ENTRADA' | 'SALIDA';
export type EstadoAsistencia =
  | 'PRESENTE'
  | 'RETARDO'
  | 'AUSENTE'
  | 'JUSTIFICADO'
  | 'INCOMPLETO'
  | 'SALIDA_ANTICIPADA';
export type EstadoNovedad = 'PENDIENTE' | 'APROBADA' | 'RECHAZADA' | 'CANCELADA';
export type TipoReporte = 'ASISTENCIA' | 'RETARDOS' | 'AUSENCIAS' | 'NOVEDADES';

export interface ApiErrorBody {
  timestamp?: string;
  status: number;
  error?: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string> | null;
}

export interface SpringPage<T> {
  content: T[];
  page?: {
    size: number;
    number: number;
    totalElements: number;
    totalPages: number;
  };
  // Fallback por si un endpoint retorna campos planos
  number?: number;
  size?: number;
  totalElements?: number;
  totalPages?: number;
}

export interface UsuarioMe {
  id: number;
  email: string;
  rol: RolUsuario;
  activo: boolean;
  ultimoAcceso: string | null;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  usuario: UsuarioMe;
}

export interface HoraOficialResponse {
  fechaHoraServidor: string;
  fecha: string;
  hora: string;
  zonaHoraria: string;
  esFestivoHoy: boolean;
  nombreFestivoHoy: string | null;
}

export interface DepartamentoResponse {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string | null;
  supervisorId: number | null;
  supervisorNombre: string | null;
  activo: boolean;
  creadoEn: string;
}

export interface EmpleadoResponse {
  id: number;
  usuarioId: number | null;
  email: string | null;
  rol: RolUsuario | null;
  departamentoId: number;
  departamentoNombre: string;
  codigoEmpleado: string;
  documentoIdentidad: string;
  nombres: string;
  apellidos: string;
  cargo: string;
  telefono: string | null;
  fechaIngreso: string;
  fechaRetiro: string | null;
  estado: EstadoEmpleado;
}

export interface TurnoResponse {
  id: number;
  nombre: string;
  horaEntrada: string;
  horaSalida: string;
  diasLaborables: number[];
  activo: boolean;
  creadoEn: string;
}

export interface EmpleadoTurnoResponse {
  id: number;
  empleadoId: number;
  turnoId: number;
  turnoNombre: string;
  fechaInicio: string;
  fechaFin: string | null;
  asignadoPorId: number;
  creadoEn: string;
}

export interface DiaFestivoResponse {
  id: number;
  fecha: string;
  nombre: string;
  descripcion: string | null;
  activo: boolean;
  creadoEn: string;
}

export interface TipoNovedadResponse {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string | null;
  justificaAusencia: boolean;
  esRemunerada: boolean;
  requiereSoporte: boolean;
  requiereAprobacion: boolean;
  activo: boolean;
}

export interface MarcacionResponse {
  id: number;
  asistenciaDiariaId: number;
  tipo: TipoMarcacion;
  fechaHoraRegistro: string;
  origen: string;
  ipOrigen: string | null;
  esAjuste: boolean;
  marcacionCorregidaId: number | null;
  registradoPorId: number;
  registradoPorEmail: string;
  motivoAjuste: string | null;
  estadoJornada: EstadoAsistencia;
  minutosRetardo: number;
  minutosTrabajados: number;
}

export interface AsistenciaDiariaResponse {
  id: number;
  empleadoId: number;
  codigoEmpleado: string;
  nombreCompleto: string;
  cargo: string;
  departamentoId: number;
  departamentoNombre: string;
  fecha: string;
  turnoId: number;
  turnoNombre: string;
  horaEntradaTurno: string;
  horaSalidaTurno: string;
  fechaHoraEntrada: string | null;
  fechaHoraSalida: string | null;
  minutosRetardo: number;
  minutosTrabajados: number;
  estado: EstadoAsistencia;
  novedadId: number | null;
  observaciones: string | null;
}

export interface MiResumenAsistenciaResponse {
  empleadoId: number;
  codigoEmpleado: string;
  nombreCompleto: string;
  cargo: string;
  departamentoNombre: string;
  turnoVigente: TurnoResponse | null;
  hoyEsLaborable: boolean;
  hoyEsFestivo: boolean;
  nombreFestivoHoy: string | null;
  jornadaHoy: AsistenciaDiariaResponse | null;
  cooldownEntradaRestanteSegundos: number;
  cooldownSalidaRestanteSegundos: number;
  resumenMes: {
    anio: number;
    mes: number;
    diasAsistidos: number;
    retardos: number;
    ausencias: number;
    novedadesAprobadas: number;
  };
  ultimasJornadas: AsistenciaDiariaResponse[];
}

export interface PanelDiarioRegistroItem {
  asistenciaId: number | null;
  empleadoId: number;
  codigoEmpleado: string;
  nombreCompleto: string;
  cargo: string;
  departamentoId: number;
  departamentoNombre: string;
  turnoNombre: string;
  horaEntradaTurno: string | null;
  horaSalidaTurno: string | null;
  fechaHoraEntrada: string | null;
  fechaHoraSalida: string | null;
  minutosRetardo: number;
  minutosTrabajados: number;
  estado: EstadoAsistencia | null;
  novedadId: number | null;
  observaciones: string | null;
}

export interface PanelDiarioResponse {
  fecha: string;
  esFestivo: boolean;
  nombreFestivo: string | null;
  plantillaActiva: number;
  presentes: number;
  retardos: number;
  ausentes: number;
  justificados: number;
  incompletos: number;
  salidasAnticipadas: number;
  sinRegistro: number;
  puntualidadPorcentaje: number;
  novedadesPendientes: number;
  registros: PanelDiarioRegistroItem[];
}

export interface CierreDiarioResponse {
  fecha: string;
  esFestivo: boolean;
  nombreFestivo: string | null;
  empleadosEvaluados: number;
  incompletosMarcados: number;
  justificadosGenerados: number;
  ausentesGenerados: number;
}

export interface NovedadResponse {
  id: number;
  empleadoId: number;
  solicitanteUsuarioId: number | null;
  codigoEmpleado: string;
  empleadoNombre: string;
  departamentoId: number;
  departamentoNombre: string;
  tipoNovedadId: number;
  tipoNovedadCodigo: string;
  tipoNovedadNombre: string;
  justificaAusencia: boolean;
  esRemunerada: boolean;
  requiereSoporte: boolean;
  fechaInicio: string;
  fechaFin: string;
  horaInicio: string | null;
  horaFin: string | null;
  motivo: string;
  tieneSoporte: boolean;
  nombreSoporte: string | null;
  estado: EstadoNovedad;
  aprobadorId: number | null;
  aprobadorEmail: string | null;
  fechaResolucion: string | null;
  comentarioResolucion: string | null;
}

export interface ContadoresNovedadResponse {
  pendientes: number;
  aprobadas: number;
  rechazadas: number;
  canceladas: number;
}

export interface ReporteKpisResponse {
  jornadasEsperadas: number;
  entradasATiempo: number;
  totalPresentes: number;
  totalRetardos: number;
  totalAusencias: number;
  totalJustificados: number;
  totalIncompletos: number;
  totalSalidasAnticipadas: number;
  porcentajePuntualidad: number;
  tasaAusentismo: number;
  totalNovedadesAprobadas: number;
  novedadesAprobadasPorTipo: Record<string, number>;
}

export interface DepartamentoPuntualidadItem {
  departamentoId: number;
  departamentoNombre: string;
  entradasATiempo: number;
  retardos: number;
  ausencias: number;
  porcentajePuntualidad: number;
  porcentajeRetardos: number;
}

export interface TendenciaSemanalItem {
  etiqueta: string;
  jornadasEsperadas: number;
  ausencias: number;
  tasaAusentismo: number;
}

export interface ReporteDetalleItem {
  asistenciaId: number;
  empleadoId: number;
  codigoEmpleado: string;
  empleadoNombre: string;
  departamentoNombre: string;
  fecha: string;
  turnoNombre: string;
  fechaHoraEntrada: string | null;
  fechaHoraSalida: string | null;
  minutosRetardo: number;
  minutosTrabajados: number;
  estado: EstadoAsistencia;
  tipoNovedadNombre: string | null;
  observaciones: string | null;
}

export interface ReporteAnalisisResponse {
  desde: string;
  hasta: string;
  tipoReporte: TipoReporte;
  diasFestivosExcluidos: number;
  kpis: ReporteKpisResponse;
  porDepartamento: DepartamentoPuntualidadItem[];
  tendenciaSemanal: TendenciaSemanalItem[];
  detalle: {
    content: ReporteDetalleItem[];
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
  };
}

export interface ResumenIaResponse {
  reporteId: number;
  resumenIa: string;
  modeloIa: string;
  iaLlmDisponible: boolean;
  kpis: ReporteKpisResponse;
  generadoEn: string;
}

export interface ReporteHistorialItem {
  id: number;
  solicitadoPorEmail: string;
  departamentoNombre: string;
  tipoReporte: string;
  formato: string;
  generadoConIa: boolean;
  promptUsuario: string | null;
  resumenIa: string | null;
  modeloIa: string | null;
  estado: string;
  creadoEn: string;
}

export interface AuditoriaResponse {
  id: number;
  usuarioId: number | null;
  entidad: string;
  entidadId: number | null;
  accion: string;
  datosAnteriores: string | null;
  datosNuevos: string | null;
  ipOrigen: string | null;
  creadoEn: string;
}

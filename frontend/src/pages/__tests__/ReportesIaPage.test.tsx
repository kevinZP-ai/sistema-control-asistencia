import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider, SESSION_STORAGE_KEY } from '../../auth/AuthContext';
import { ToastProvider } from '../../hooks/useToast';
import { novedadApi, orgApi, reporteApi, sistemaApi } from '../../api/endpoints';
import { ReportesIaPage } from '../ReportesIaPage';

function renderAsRrhh(ui: React.ReactElement) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  localStorage.setItem(
    SESSION_STORAGE_KEY,
    JSON.stringify({
      token: 'jwt-rrhh',
      usuario: { id: 2, email: 'rrhh@empresa.com', rol: 'ADMIN_RRHH', activo: true, ultimoAcceso: null },
    })
  );
  return render(
    <QueryClientProvider client={qc}>
      <ToastProvider>
        <AuthProvider>
          <MemoryRouter>{ui}</MemoryRouter>
        </AuthProvider>
      </ToastProvider>
    </QueryClientProvider>
  );
}

describe('ReportesIaPage', () => {
  it('renderiza KPIs, gráficas, ejecuta Asistente IA con aviso de fallback y dispara exportación CSV/PDF', async () => {
    const user = userEvent.setup();
    vi.spyOn(sistemaApi, 'horaOficial').mockResolvedValue({
      fechaHoraServidor: '2026-12-28T09:00:00-05:00',
      fecha: '2026-12-28',
      hora: '09:00:00',
      zonaHoraria: 'America/Bogota',
      esFestivoHoy: false,
      nombreFestivoHoy: null,
    });
    vi.spyOn(novedadApi, 'contadores').mockResolvedValue({ pendientes: 2, aprobadas: 1, rechazadas: 0, canceladas: 0 });
    vi.spyOn(orgApi, 'listarDepartamentos').mockResolvedValue([
      { id: 1, codigo: 'TEC', nombre: 'Tecnología', descripcion: null, supervisorId: 2, supervisorNombre: 'Carlos Ramírez', activo: true, creadoEn: '2026-01-01T00:00:00Z' },
    ]);
    vi.spyOn(orgApi, 'listarEmpleados').mockResolvedValue({
      content: [
        {
          id: 3,
          usuarioId: 4,
          email: 'empleado@empresa.com',
          rol: 'EMPLEADO',
          departamentoId: 1,
          departamentoNombre: 'Tecnología',
          codigoEmpleado: 'EMP-003',
          documentoIdentidad: '1018940221',
          nombres: 'Mateo',
          apellidos: 'Vargas',
          cargo: 'Desarrollador Backend',
          telefono: '3007778899',
          fechaIngreso: '2025-03-10',
          fechaRetiro: null,
          estado: 'ACTIVO',
        },
      ],
      page: { size: 200, number: 0, totalElements: 1, totalPages: 1 },
    });
    vi.spyOn(reporteApi, 'analizar').mockResolvedValue({
      desde: '2026-12-01',
      hasta: '2026-12-28',
      tipoReporte: 'ASISTENCIA',
      diasFestivosExcluidos: 2,
      kpis: {
        jornadasEsperadas: 30,
        entradasATiempo: 22,
        totalPresentes: 20,
        totalRetardos: 3,
        totalAusencias: 2,
        totalJustificados: 1,
        totalIncompletos: 1,
        totalSalidasAnticipadas: 1,
        porcentajePuntualidad: 88.0,
        tasaAusentismo: 6.7,
        totalNovedadesAprobadas: 1,
        novedadesAprobadasPorTipo: { 'Incapacidad médica': 1 },
      },
      porDepartamento: [
        {
          departamentoId: 1,
          departamentoNombre: 'Tecnología',
          entradasATiempo: 9,
          retardos: 1,
          ausencias: 1,
          porcentajePuntualidad: 90.0,
          porcentajeRetardos: 10.0,
        },
      ],
      tendenciaSemanal: [
        { etiqueta: 'Sem 1', jornadasEsperadas: 10, ausencias: 1, tasaAusentismo: 10.0 },
        { etiqueta: 'Sem 2', jornadasEsperadas: 10, ausencias: 0, tasaAusentismo: 0.0 },
        { etiqueta: 'Actual', jornadasEsperadas: 10, ausencias: 1, tasaAusentismo: 10.0 },
      ],
      detalle: {
        content: [
          {
            asistenciaId: 101,
            empleadoId: 3,
            codigoEmpleado: 'EMP-003',
            empleadoNombre: 'Mateo Vargas',
            departamentoNombre: 'Tecnología',
            fecha: '2026-12-22',
            turnoNombre: 'Turno Administrativo',
            fechaHoraEntrada: '2026-12-22T08:14:22-05:00',
            fechaHoraSalida: '2026-12-22T17:06:10-05:00',
            minutosRetardo: 15,
            minutosTrabajados: 531,
            estado: 'RETARDO',
            tipoNovedadNombre: null,
            observaciones: null,
          },
        ],
        page: 0,
        size: 20,
        totalElements: 1,
        totalPages: 1,
      },
    });
    vi.spyOn(reporteApi, 'historial').mockResolvedValue({
      content: [],
      page: { size: 20, number: 0, totalElements: 0, totalPages: 0 },
    });

    const iaSpy = vi.spyOn(reporteApi, 'generarResumenIa').mockResolvedValue({
      reporteId: 55,
      resumenIa: 'La puntualidad global alcanzó 88.0% con 2 ausencias injustificadas.',
      modeloIa: 'fallback-analitico-local',
      iaLlmDisponible: false,
      kpis: {
        jornadasEsperadas: 30,
        entradasATiempo: 22,
        totalPresentes: 20,
        totalRetardos: 3,
        totalAusencias: 2,
        totalJustificados: 1,
        totalIncompletos: 1,
        totalSalidasAnticipadas: 1,
        porcentajePuntualidad: 88.0,
        tasaAusentismo: 6.7,
        totalNovedadesAprobadas: 1,
        novedadesAprobadasPorTipo: { 'Incapacidad médica': 1 },
      },
      generadoEn: '2026-12-28T09:05:00-05:00',
    });

    const csvSpy = vi.spyOn(reporteApi, 'exportarCsv').mockResolvedValue();
    const pdfSpy = vi.spyOn(reporteApi, 'exportarPdf').mockResolvedValue();

    renderAsRrhh(<ReportesIaPage />);

    await waitFor(() => {
      expect(screen.getByText('88.0%')).toBeInTheDocument();
      expect(screen.getByText('6.7%')).toBeInTheDocument();
      expect(screen.getByText('Mateo Vargas')).toBeInTheDocument();
    });

    expect(screen.getByText('90.0% / 10.0%')).toBeInTheDocument();

    // Enviar prompt IA
    await user.type(
      screen.getByLabelText(/consulta al asistente de reportes ia/i),
      'Resume retardos de diciembre'
    );
    await user.click(screen.getByRole('button', { name: /analizar con ia/i }));

    await waitFor(() => {
      expect(iaSpy).toHaveBeenCalledTimes(1);
      expect(screen.getByText(/La puntualidad global alcanzó 88.0%/i)).toBeInTheDocument();
      expect(screen.getByText(/fallback-analitico-local/i)).toBeInTheDocument();
    });

    // Exportar CSV y PDF
    await user.click(screen.getByRole('button', { name: /exportar csv/i }));
    await user.click(screen.getByRole('button', { name: /exportar pdf/i }));

    await waitFor(() => {
      expect(csvSpy).toHaveBeenCalledTimes(1);
      expect(pdfSpy).toHaveBeenCalledTimes(1);
    });
  });
});

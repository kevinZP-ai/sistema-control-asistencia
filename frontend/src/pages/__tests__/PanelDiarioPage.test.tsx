import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider, SESSION_STORAGE_KEY } from '../../auth/AuthContext';
import { ToastProvider } from '../../hooks/useToast';
import { asistenciaApi, novedadApi, orgApi, sistemaApi } from '../../api/endpoints';
import { PanelDiarioPage } from '../PanelDiarioPage';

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

describe('PanelDiarioPage', () => {
  it('renderiza KPIs del día y valida motivo mínimo de 10 caracteres en ajuste auditado', async () => {
    const user = userEvent.setup();
    vi.spyOn(sistemaApi, 'horaOficial').mockResolvedValue({
      fechaHoraServidor: '2026-12-28T08:42:15-05:00',
      fecha: '2026-12-28',
      hora: '08:42:15',
      zonaHoraria: 'America/Bogota',
      esFestivoHoy: false,
      nombreFestivoHoy: null,
    });
    vi.spyOn(novedadApi, 'contadores').mockResolvedValue({ pendientes: 2, aprobadas: 1, rechazadas: 0, canceladas: 0 });
    vi.spyOn(orgApi, 'listarDepartamentos').mockResolvedValue([
      { id: 2, codigo: 'TEC', nombre: 'Tecnología', descripcion: null, supervisorId: 2, supervisorNombre: 'Carlos Ramírez', activo: true, creadoEn: '2026-01-01T00:00:00Z' },
    ]);
    vi.spyOn(orgApi, 'listarEmpleados').mockResolvedValue({
      content: [
        {
          id: 3,
          usuarioId: 4,
          email: 'empleado@empresa.com',
          rol: 'EMPLEADO',
          departamentoId: 2,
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
    vi.spyOn(asistenciaApi, 'panelDiario').mockResolvedValue({
      fecha: '2026-12-28',
      esFestivo: false,
      nombreFestivo: null,
      plantillaActiva: 3,
      presentes: 2,
      retardos: 1,
      ausentes: 0,
      justificados: 0,
      incompletos: 0,
      salidasAnticipadas: 0,
      sinRegistro: 0,
      puntualidadPorcentaje: 66.7,
      novedadesPendientes: 2,
      registros: [
        {
          asistenciaId: 10,
          empleadoId: 3,
          codigoEmpleado: 'EMP-003',
          nombreCompleto: 'Mateo Vargas',
          cargo: 'Desarrollador Backend',
          departamentoId: 2,
          departamentoNombre: 'Tecnología',
          turnoNombre: 'Turno Administrativo',
          horaEntradaTurno: '08:00:00',
          horaSalidaTurno: '17:00:00',
          fechaHoraEntrada: '2026-12-28T08:18:45-05:00',
          fechaHoraSalida: null,
          minutosRetardo: 19,
          minutosTrabajados: 0,
          estado: 'RETARDO',
          novedadId: null,
          observaciones: null,
        },
      ],
    });
    const ajusteSpy = vi.spyOn(asistenciaApi, 'registrarAjuste');

    renderAsRrhh(<PanelDiarioPage />);

    await waitFor(() => {
      expect(screen.getByText('Mateo Vargas')).toBeInTheDocument();
      expect(screen.getAllByText('66.7%').length).toBeGreaterThanOrEqual(1);
    });

    await user.click(screen.getByRole('button', { name: /registrar ajuste auditado/i }));
    await user.type(screen.getByLabelText(/motivo del ajuste/i), 'Corto');
    await user.click(screen.getByRole('button', { name: /guardar ajuste/i }));

    expect(screen.getByText(/al menos 10 caracteres/i)).toBeInTheDocument();
    expect(ajusteSpy).not.toHaveBeenCalled();
  });
});

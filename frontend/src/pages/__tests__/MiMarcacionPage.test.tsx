import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider, SESSION_STORAGE_KEY } from '../../auth/AuthContext';
import { ToastProvider } from '../../hooks/useToast';
import { asistenciaApi, novedadApi, sistemaApi } from '../../api/endpoints';
import { MiMarcacionPage } from '../MiMarcacionPage';

function renderWithProviders(ui: React.ReactElement) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  localStorage.setItem(
    SESSION_STORAGE_KEY,
    JSON.stringify({
      token: 'jwt-emp',
      usuario: { id: 4, email: 'empleado@empresa.com', rol: 'EMPLEADO', activo: true, ultimoAcceso: null },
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

describe('MiMarcacionPage', () => {
  it('muestra turno vigente, reloj oficial y permite registrar ENTRADA', async () => {
    const user = userEvent.setup();
    vi.spyOn(sistemaApi, 'horaOficial').mockResolvedValue({
      fechaHoraServidor: '2026-12-28T07:58:24-05:00',
      fecha: '2026-12-28',
      hora: '07:58:24',
      zonaHoraria: 'America/Bogota',
      esFestivoHoy: false,
      nombreFestivoHoy: null,
    });
    vi.spyOn(novedadApi, 'contadores').mockResolvedValue({ pendientes: 1, aprobadas: 1, rechazadas: 0, canceladas: 0 });
    vi.spyOn(asistenciaApi, 'miResumen').mockResolvedValue({
      empleadoId: 3,
      codigoEmpleado: 'EMP-003',
      nombreCompleto: 'Mateo Vargas',
      cargo: 'Desarrollador Backend',
      departamentoNombre: 'Tecnología',
      turnoVigente: {
        id: 1,
        nombre: 'Turno Administrativo',
        horaEntrada: '08:00:00',
        horaSalida: '17:00:00',
        diasLaborables: [1, 2, 3, 4, 5],
        activo: true,
        creadoEn: '2026-01-01T00:00:00Z',
      },
      hoyEsLaborable: true,
      hoyEsFestivo: false,
      nombreFestivoHoy: null,
      jornadaHoy: null,
      cooldownEntradaRestanteSegundos: 0,
      cooldownSalidaRestanteSegundos: 0,
      resumenMes: { anio: 2026, mes: 12, diasAsistidos: 18, retardos: 1, ausencias: 0, novedadesAprobadas: 1 },
      ultimasJornadas: [],
    });
    const registrarSpy = vi.spyOn(asistenciaApi, 'registrarMarcacion').mockResolvedValue({
      id: 99,
      asistenciaDiariaId: 50,
      tipo: 'ENTRADA',
      fechaHoraRegistro: '2026-12-28T07:58:24-05:00',
      origen: 'WEB',
      ipOrigen: '127.0.0.1',
      esAjuste: false,
      marcacionCorregidaId: null,
      registradoPorId: 4,
      registradoPorEmail: 'empleado@empresa.com',
      motivoAjuste: null,
      estadoJornada: 'PRESENTE',
      minutosRetardo: 0,
      minutosTrabajados: 0,
    });

    renderWithProviders(<MiMarcacionPage />);

    await waitFor(() => {
      expect(screen.getByText(/Turno Administrativo/i)).toBeInTheDocument();
    });

    const btnSalida = screen.getByRole('button', { name: /registrar salida/i });
    expect(btnSalida).toBeDisabled();

    await user.click(screen.getByRole('button', { name: /registrar entrada/i }));
    await waitFor(() => {
      expect(registrarSpy).toHaveBeenCalledWith('ENTRADA', 'WEB');
    });
  });
});

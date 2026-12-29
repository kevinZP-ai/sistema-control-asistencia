import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider, SESSION_STORAGE_KEY } from '../../auth/AuthContext';
import { ToastProvider } from '../../hooks/useToast';
import { novedadApi, orgApi, sistemaApi } from '../../api/endpoints';
import { OrganizacionPage } from '../OrganizacionPage';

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

describe('OrganizacionPage', () => {
  it('valida en UI que horaSalida > horaEntrada al crear turno sin tolerancia', async () => {
    const user = userEvent.setup();
    vi.spyOn(sistemaApi, 'horaOficial').mockResolvedValue({
      fechaHoraServidor: '2026-12-28T09:00:00-05:00',
      fecha: '2026-12-28',
      hora: '09:00:00',
      zonaHoraria: 'America/Bogota',
      esFestivoHoy: false,
      nombreFestivoHoy: null,
    });
    vi.spyOn(novedadApi, 'contadores').mockResolvedValue({ pendientes: 0, aprobadas: 0, rechazadas: 0, canceladas: 0 });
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
      page: { size: 15, number: 0, totalElements: 1, totalPages: 1 },
    });
    vi.spyOn(orgApi, 'listarTurnos').mockResolvedValue([
      { id: 1, nombre: 'Turno Administrativo', horaEntrada: '08:00:00', horaSalida: '17:00:00', diasLaborables: [1, 2, 3, 4, 5], activo: true, creadoEn: '2026-01-01T00:00:00Z' },
    ]);
    vi.spyOn(orgApi, 'listarFestivos').mockResolvedValue([
      { id: 1, fecha: '2026-12-25', nombre: 'Navidad', descripcion: 'Festivo nacional', activo: true, creadoEn: '2026-01-01T00:00:00Z' },
    ]);
    const crearTurnoSpy = vi.spyOn(orgApi, 'crearTurno');

    renderAsRrhh(<OrganizacionPage />);

    await waitFor(() => {
      expect(screen.getByText('Mateo Vargas')).toBeInTheDocument();
    });

    await user.click(screen.getByRole('tab', { name: /plantillas de turnos/i }));
    await user.click(screen.getByRole('button', { name: /nuevo turno/i }));

    await user.type(screen.getByLabelText(/nombre del turno/i), 'Turno Nocturno Invalido');
    await user.clear(screen.getByLabelText(/hora de entrada/i));
    await user.type(screen.getByLabelText(/hora de entrada/i), '18:00');
    await user.clear(screen.getByLabelText(/hora de salida/i));
    await user.type(screen.getByLabelText(/hora de salida/i), '08:00');
    await user.click(screen.getByRole('button', { name: /guardar turno/i }));

    expect(screen.getByText(/posterior a la hora de entrada/i)).toBeInTheDocument();
    expect(crearTurnoSpy).not.toHaveBeenCalled();
  });
});

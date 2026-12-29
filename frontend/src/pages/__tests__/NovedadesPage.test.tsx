import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider, SESSION_STORAGE_KEY } from '../../auth/AuthContext';
import { ToastProvider } from '../../hooks/useToast';
import { novedadApi, orgApi, sistemaApi } from '../../api/endpoints';
import { NovedadesPage } from '../NovedadesPage';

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

describe('NovedadesPage', () => {
  it('impide rechazar sin comentario obligatorio y rechaza archivo no permitido en Nueva Solicitud', async () => {
    const user = userEvent.setup();
    vi.spyOn(sistemaApi, 'horaOficial').mockResolvedValue({
      fechaHoraServidor: '2026-12-28T09:00:00-05:00',
      fecha: '2026-12-28',
      hora: '09:00:00',
      zonaHoraria: 'America/Bogota',
      esFestivoHoy: false,
      nombreFestivoHoy: null,
    });
    vi.spyOn(novedadApi, 'contadores').mockResolvedValue({ pendientes: 1, aprobadas: 2, rechazadas: 0, canceladas: 0 });
    vi.spyOn(orgApi, 'listarDepartamentos').mockResolvedValue([
      { id: 1, codigo: 'TEC', nombre: 'Tecnología', descripcion: null, supervisorId: 2, supervisorNombre: 'Carlos Ramírez', activo: true, creadoEn: '2026-01-01T00:00:00Z' },
    ]);
    vi.spyOn(orgApi, 'listarTiposNovedad').mockResolvedValue([
      {
        id: 1,
        codigo: 'INCAPACIDAD_MEDICA',
        nombre: 'Incapacidad médica',
        descripcion: 'EPS',
        justificaAusencia: true,
        esRemunerada: true,
        requiereSoporte: true,
        requiereAprobacion: true,
        activo: true,
      },
    ]);
    vi.spyOn(novedadApi, 'listar').mockResolvedValue({
      content: [
        {
          id: 10,
          empleadoId: 3,
          solicitanteUsuarioId: 4,
          codigoEmpleado: 'EMP-003',
          empleadoNombre: 'Mateo Vargas',
          departamentoId: 1,
          departamentoNombre: 'Tecnología',
          tipoNovedadId: 1,
          tipoNovedadCodigo: 'INCAPACIDAD_MEDICA',
          tipoNovedadNombre: 'Incapacidad médica',
          justificaAusencia: true,
          esRemunerada: true,
          requiereSoporte: true,
          fechaInicio: '2026-12-30',
          fechaFin: '2026-12-30',
          horaInicio: null,
          horaFin: null,
          motivo: 'Incapacidad EPS por gripe',
          tieneSoporte: true,
          nombreSoporte: 'abc.pdf',
          estado: 'PENDIENTE',
          aprobadorId: null,
          aprobadorEmail: null,
          fechaResolucion: null,
          comentarioResolucion: null,
        },
      ],
      page: { size: 20, number: 0, totalElements: 1, totalPages: 1 },
    });

    const rechazarSpy = vi.spyOn(novedadApi, 'rechazar');

    renderAsRrhh(<NovedadesPage />);

    await waitFor(() => {
      expect(screen.getAllByText('Mateo Vargas').length).toBeGreaterThanOrEqual(1);
    });

    // Intentar rechazar sin comentario -> alerta y NO llama API
    await user.click(screen.getByRole('button', { name: /rechazar/i }));
    expect(screen.getByText(/comentario de resolución es obligatorio/i)).toBeInTheDocument();
    expect(rechazarSpy).not.toHaveBeenCalled();

    // Abrir Nueva Solicitud y subir archivo .exe -> validación cliente bloquea
    await user.click(screen.getByRole('button', { name: /nueva solicitud/i }));
    const fileInput = screen.getByLabelText(/soporte documental/i);
    const badFile = new File(['malware'], 'virus.exe', { type: 'application/x-msdownload' });
    fireEvent.change(fileInput, { target: { files: [badFile] } });

    expect(screen.getByText(/solo se permiten archivos pdf, jpg o png/i)).toBeInTheDocument();
  });
});

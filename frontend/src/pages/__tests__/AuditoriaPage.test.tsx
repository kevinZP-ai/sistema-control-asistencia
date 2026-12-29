import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider, SESSION_STORAGE_KEY } from '../../auth/AuthContext';
import { ToastProvider } from '../../hooks/useToast';
import { auditoriaApi, novedadApi, sistemaApi } from '../../api/endpoints';
import { AuditoriaPage } from '../AuditoriaPage';

function renderAsAdminTi(ui: React.ReactElement) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  localStorage.setItem(
    SESSION_STORAGE_KEY,
    JSON.stringify({
      token: 'jwt-ti',
      usuario: { id: 1, email: 'admin.ti@empresa.com', rol: 'ADMIN_SISTEMA', activo: true, ultimoAcceso: null },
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

describe('AuditoriaPage', () => {
  it('renderiza la bitácora JSONB y permite inspeccionar datos anteriores y nuevos', async () => {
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
    vi.spyOn(auditoriaApi, 'listar').mockResolvedValue({
      content: [
        {
          id: 99,
          usuarioId: 2,
          entidad: 'MARCACIONES',
          entidadId: 501,
          accion: 'AJUSTE_MANUAL',
          datosAnteriores: '{"estado":"RETARDO","minutosRetardo":15}',
          datosNuevos: '{"estado":"PRESENTE","motivoAjuste":"Falla de red corporativa"}',
          ipOrigen: '127.0.0.1',
          creadoEn: '2026-12-28T08:40:00-05:00',
        },
      ],
      page: { size: 20, number: 0, totalElements: 1, totalPages: 1 },
    });

    renderAsAdminTi(<AuditoriaPage />);

    await waitFor(() => {
      expect(screen.getAllByText('MARCACIONES').length).toBeGreaterThanOrEqual(2);
      expect(screen.getByText('AJUSTE_MANUAL')).toBeInTheDocument();
      expect(screen.getByText('#501')).toBeInTheDocument();
    });

    await user.click(screen.getByRole('button', { name: /ver json/i }));

    expect(screen.getByText(/Falla de red corporativa/i)).toBeInTheDocument();
    expect(screen.getByText(/minutosRetardo/i)).toBeInTheDocument();
  });
});

import { expect, test, type Page } from '@playwright/test';

const SCREENSHOT_DIR = process.env.E2E_SCREENSHOT_DIR || '';

async function maybeShot(page: Page, name: string) {
  if (SCREENSHOT_DIR) {
    await page.screenshot({ path: `${SCREENSHOT_DIR}/${name}.png`, fullPage: false });
  }
}

async function loginAs(page: Page, email: string, password = 'Admin123*') {
  await page.goto('/login');
  await page.getByLabel(/correo electrónico/i).fill(email);
  await page.getByLabel(/^contraseña$/i).fill(password);
  await page.getByRole('button', { name: /ingresar/i }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

async function assertNoHorizontalOverflow(page: Page, label: string) {
  const overflow = await page.evaluate(() => ({
    scrollWidth: document.documentElement.scrollWidth,
    clientWidth: document.documentElement.clientWidth,
  }));
  expect(
    overflow.scrollWidth,
    `Desbordamiento horizontal detectado en ${label}: scrollWidth=${overflow.scrollWidth}, clientWidth=${overflow.clientWidth}`
  ).toBeLessThanOrEqual(overflow.clientWidth + 2);
}

test.describe.serial('MVP AsistIA — Pruebas Funcionales E2E y Usabilidad Multi-Rol', () => {
  test('1. Autenticación, persistencia en recarga F5 y protección RBAC (RF-01, RF-02)', async ({ page }) => {
    const pageErrors: string[] = [];
    page.on('pageerror', (e) => pageErrors.push(e.message));

    await page.goto('/');
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByText(/Control de asistencia confiable/i)).toBeVisible();
    await maybeShot(page, '01-login-desktop');

    // Credenciales inválidas
    await page.getByLabel(/correo electrónico/i).fill('empleado@empresa.com');
    await page.getByLabel(/^contraseña$/i).fill('ClaveIncorrecta99');
    await page.getByRole('button', { name: /ingresar/i }).click();
    await expect(page.getByRole('alert')).toBeVisible();

    // Login válido EMPLEADO
    await page.getByLabel(/^contraseña$/i).fill('Admin123*');
    await page.getByRole('button', { name: /ingresar/i }).click();
    await expect(page).toHaveURL(/\/mi-marcacion$/);
    await expect(page.getByText(/Turno Administrativo/i)).toBeVisible();

    // Recarga F5: sesión debe mantenerse intacta sin 401 espurio
    await page.reload();
    await expect(page).toHaveURL(/\/mi-marcacion$/);
    await expect(page.getByText(/Turno Administrativo/i)).toBeVisible();

    // RBAC: EMPLEADO no puede acceder a /auditoria ni /panel-diario
    await page.goto('/auditoria');
    await expect(page).toHaveURL(/\/mi-marcacion$/);
    await page.goto('/panel-diario');
    await expect(page).toHaveURL(/\/mi-marcacion$/);

    expect(pageErrors).toEqual([]);
  });

  test('2. Portal Empleado: marcación real de ENTRADA con hora oficial e historial (RF-08..11)', async ({ page }) => {
    const pageErrors: string[] = [];
    page.on('pageerror', (e) => pageErrors.push(e.message));

    await loginAs(page, 'empleado@empresa.com');
    await expect(page).toHaveURL(/\/mi-marcacion$/);
    await expect(page.getByText(/Turno Administrativo/i)).toBeVisible();
    await expect(page.getByText(/Hora oficial/i).first()).toBeVisible();

    const btnEntrada = page.getByRole('button', { name: /registrar entrada/i });
    const btnSalida = page.getByRole('button', { name: /registrar salida/i });
    if (await btnEntrada.isVisible()) {
      await btnEntrada.click();
      await expect(page.getByRole('button', { name: /entrada registrada/i })).toBeVisible();
      await expect(btnSalida).toBeEnabled();
    } else {
      await expect(page.getByRole('button', { name: /entrada registrada/i })).toBeVisible();
      await expect(
        btnSalida.or(page.getByRole('button', { name: /salida registrada/i }))
      ).toBeVisible();
    }
    await maybeShot(page, '03-mi-marcacion-desktop');

    // Navegar a Mi Historial y verificar registros exactos
    await page.getByRole('link', { name: /mi historial/i }).click();
    await expect(page).toHaveURL(/\/mi-historial$/);
    await expect(page.getByText(/Registro personal de jornadas/i)).toBeVisible();
    await expect(page.locator('tbody tr').first()).toBeVisible();

    expect(pageErrors).toEqual([]);
  });

  test('3. Supervisor: acotamiento de Panel Diario y segregación en Novedades (RF-12, RF-16)', async ({ page }) => {
    const pageErrors: string[] = [];
    page.on('pageerror', (e) => pageErrors.push(e.message));

    await loginAs(page, 'supervisor@empresa.com');
    await expect(page).toHaveURL(/\/panel-diario$/);
    await expect(page.getByText('Mateo Vargas')).toBeVisible();
    // Supervisor de Tecnología no debe ver a Laura Mendoza (RR.HH.)
    await expect(page.getByText('Laura Mendoza')).toHaveCount(0);

    // En Novedades: su propia solicitud pendiente no debe permitir auto-aprobación
    await page.getByRole('link', { name: /^novedades/i }).click();
    await expect(page).toHaveURL(/\/novedades$/);
    const ownItem = page.locator('ul li button').filter({ hasText: 'Carlos Ramírez' }).first();
    await expect(ownItem).toBeVisible();
    await ownItem.click();
    await expect(page.getByText(/un supervisor no puede aprobar ni rechazar su propia solicitud/i)).toBeVisible();
    await expect(page.getByRole('button', { name: /aprobar novedad/i })).toHaveCount(0);

    expect(pageErrors).toEqual([]);
  });

  test('4. Admin RR.HH.: Panel Diario, Organización (4 pestañas) y Novedad con PDF + Aprobación (RF-03..07, RF-13..17)', async ({ page }) => {
    const pageErrors: string[] = [];
    page.on('pageerror', (e) => pageErrors.push(e.message));

    await loginAs(page, 'rrhh@empresa.com');
    await expect(page).toHaveURL(/\/panel-diario$/);
    await expect(page.getByText('Laura Mendoza').first()).toBeVisible();
    await maybeShot(page, '02-panel-diario-desktop');

    // Validar modal Ajuste Auditado (< 10 caracteres bloqueado)
    await page.getByRole('button', { name: /registrar ajuste auditado/i }).click();
    await page.getByLabel(/motivo del ajuste/i).fill('Corto');
    await page.getByRole('button', { name: /guardar ajuste/i }).click();
    await expect(page.getByText(/al menos 10 caracteres/i)).toBeVisible();
    await page.getByRole('button', { name: /cerrar ventana/i }).click();

    // Organización: 4 pestañas, validación turno sin tolerancia e historial en SlideOver
    await page.getByRole('link', { name: /empleados, turnos y festivos/i }).click();
    await expect(page).toHaveURL(/\/organizacion$/);
    await expect(page.getByText('Mateo Vargas')).toBeVisible();
    await maybeShot(page, '04-organizacion-desktop');

    await page.getByRole('button', { name: /^turnos$/i }).first().click();
    await expect(page.getByText(/Historial de vigencias/i)).toBeVisible();
    await page.getByRole('button', { name: /cerrar panel lateral/i }).click();

    await page.getByRole('tab', { name: /departamentos/i }).click();
    await expect(page.getByText('Tecnología')).toBeVisible();

    await page.getByRole('tab', { name: /plantillas de turnos/i }).click();
    await page.getByRole('button', { name: /nuevo turno/i }).click();
    await page.getByLabel(/nombre del turno/i).fill('Turno Inválido E2E');
    await page.getByLabel(/hora de entrada/i).fill('18:00');
    await page.getByLabel(/hora de salida/i).fill('08:00');
    await page.getByRole('button', { name: /guardar turno/i }).click();
    await expect(page.getByRole('alert')).toContainText(/posterior a la hora de entrada/i);
    await page.getByRole('button', { name: /cerrar ventana/i }).click();

    await page.getByRole('tab', { name: /días festivos/i }).click();
    await page.locator('#festivo-anio').selectOption('2026');
    await expect(page.getByRole('cell', { name: 'Navidad' })).toBeVisible();

    // Novedades: validación rechazo sin comentario + radicación con soporte PDF válido + aprobación
    await page.getByRole('link', { name: /^novedades/i }).click();
    await expect(page).toHaveURL(/\/novedades$/);
    await expect(page.locator('ul li button').first()).toBeVisible();
    await maybeShot(page, '05-novedades-desktop');

    await page.getByRole('button', { name: /^rechazar$/i }).click();
    await expect(page.getByText(/comentario de resolución es obligatorio/i)).toBeVisible();

    // Nueva solicitud con PDF real (magic bytes %PDF-1.4) para probar volumen uploads_data en Docker
    const uniqueDay = String((Math.floor(Date.now() / 1000) % 20) + 5).padStart(2, '0');
    const uniqueDate = `2027-02-${uniqueDay}`;
    await page.getByRole('button', { name: /nueva solicitud/i }).click();
    await page.getByLabel(/fecha inicio/i).fill(uniqueDate);
    await page.getByLabel(/fecha fin/i).fill(uniqueDate);
    await page.getByLabel(/motivo \/ justificación/i).fill('Prueba E2E con soporte PDF real en contenedor Docker');
    await page.getByLabel(/soporte documental/i).setInputFiles({
      name: 'soporte-e2e.pdf',
      mimeType: 'application/pdf',
      buffer: Buffer.from('%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n'),
    });
    await page.getByRole('button', { name: /enviar solicitud/i }).click();
    await expect(page.getByText(/Prueba E2E con soporte PDF real en contenedor Docker/i)).toBeVisible();
    await expect(page.getByRole('button', { name: /ver archivo/i })).toBeVisible();

    // Aprobar novedad recién radicada y esperar respuesta del servidor
    const aprobarPromise = page.waitForResponse(
      (res) => res.url().includes('/aprobar') && res.status() === 200
    );
    await page.getByRole('button', { name: /aprobar novedad/i }).click();
    await aprobarPromise;
    await page.getByRole('tab', { name: /aprobadas/i }).click();
    await expect(page.locator('ul li button').filter({ hasText: 'Laura Mendoza' }).first()).toBeVisible();

    expect(pageErrors).toEqual([]);
  });

  test('5. Reportes, Asistente IA (degradación elegante), Exportación CSV/PDF e Historial (RF-18..22)', async ({ page }) => {
    const pageErrors: string[] = [];
    page.on('pageerror', (e) => pageErrors.push(e.message));

    await loginAs(page, 'rrhh@empresa.com');
    await page.getByRole('link', { name: /reportes e ia/i }).click();
    await expect(page).toHaveURL(/\/reportes$/);

    // Esperar KPIs y gráficas
    await expect(page.getByText('% Puntualidad')).toBeVisible();
    await expect(page.getByText('Tasa de Ausentismo')).toBeVisible();
    await expect(page.getByRole('img', { name: /tendencia semanal de ausentismo/i })).toBeVisible();

    // Ejecutar Asistente IA con chip sugerido
    await page.getByRole('button', { name: /resumen ejecutivo para gerencia/i }).click();
    await expect(page.getByText(/Resumen Ejecutivo IA/i)).toBeVisible();
    await expect(page.getByText(/fallback-analitico-local|llama3\.2/i).first()).toBeVisible();
    await maybeShot(page, '06-reportes-ia-desktop');

    // Descarga real CSV y PDF
    const csvDownloadPromise = page.waitForEvent('download');
    await page.getByRole('button', { name: /exportar csv/i }).click();
    const csvDownload = await csvDownloadPromise;
    expect(csvDownload.suggestedFilename()).toMatch(/\.csv$/i);

    const pdfDownloadPromise = page.waitForEvent('download');
    await page.getByRole('button', { name: /exportar pdf/i }).click();
    const pdfDownload = await pdfDownloadPromise;
    expect(pdfDownload.suggestedFilename()).toMatch(/\.pdf$/i);

    // Pestaña Historial de reportes
    await page.getByRole('tab', { name: /historial de reportes/i }).click();
    await expect(page.locator('tbody tr').first()).toBeVisible();

    expect(pageErrors).toEqual([]);
  });

  test('6. Admin TI: Bitácora de Auditoría JSONB y visor antes/después (RNF-09)', async ({ page }) => {
    const pageErrors: string[] = [];
    page.on('pageerror', (e) => pageErrors.push(e.message));

    await loginAs(page, 'admin.ti@empresa.com');
    await expect(page).toHaveURL(/\/auditoria$/);
    await expect(page.getByText(/Bitácora inmutable de eventos críticos/i)).toBeVisible();
    await expect(page.locator('tbody tr').first()).toBeVisible();

    await page.getByRole('button', { name: /ver json/i }).first().click();
    await expect(page.getByText('Datos anteriores')).toBeVisible();
    await expect(page.getByText('Datos nuevos')).toBeVisible();
    await maybeShot(page, '07-auditoria-desktop');

    expect(pageErrors).toEqual([]);
  });

  test('7. Usabilidad y Responsividad: escritorio (1440x900) y móvil (390x844) sin desbordamiento', async ({ page }) => {
    const pageErrors: string[] = [];
    page.on('pageerror', (e) => pageErrors.push(e.message));

    await loginAs(page, 'rrhh@empresa.com');

    // Desktop 1440x900
    await page.setViewportSize({ width: 1440, height: 900 });
    for (const route of ['/panel-diario', '/organizacion', '/novedades', '/reportes']) {
      await page.goto(route);
      await page.waitForLoadState('networkidle');
      await assertNoHorizontalOverflow(page, `desktop ${route}`);
    }

    // Mobile 390x844 + menú hamburguesa
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/panel-diario');
    await page.waitForLoadState('networkidle');
    await assertNoHorizontalOverflow(page, 'mobile /panel-diario');
    await maybeShot(page, '08-panel-diario-mobile');

    await page.getByRole('button', { name: /abrir menú/i }).click();
    await expect(page.getByRole('button', { name: /cerrar menú/i })).toBeVisible();
    await page.getByRole('button', { name: /cerrar menú/i }).click();

    for (const route of ['/organizacion', '/novedades', '/reportes']) {
      await page.goto(route);
      await page.waitForLoadState('networkidle');
      await assertNoHorizontalOverflow(page, `mobile ${route}`);
    }

    expect(pageErrors).toEqual([]);
  });
});

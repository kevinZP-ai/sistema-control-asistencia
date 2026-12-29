import type { ApiErrorBody } from '../types/api';

const BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '');

let tokenProvider: () => string | null = () => null;
let unauthorizedHandler: (() => void) | null = null;

export function configureApiAuth(
  getToken: () => string | null,
  onUnauthorized: () => void
) {
  tokenProvider = getToken;
  unauthorizedHandler = onUnauthorized;
}

export class ApiClientError extends Error {
  status: number;
  fieldErrors?: Record<string, string> | null;

  constructor(status: number, message: string, fieldErrors?: Record<string, string> | null) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export function buildQuery(params: Record<string, string | number | boolean | null | undefined>): string {
  const qs = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      qs.set(key, String(value));
    }
  });
  const text = qs.toString();
  return text ? `?${text}` : '';
}

async function parseError(response: Response): Promise<ApiClientError> {
  try {
    const body = (await response.json()) as Partial<ApiErrorBody>;
    return new ApiClientError(
      response.status,
      body.message || `Error de servidor (${response.status}).`,
      body.fieldErrors ?? null
    );
  } catch {
    return new ApiClientError(
      response.status,
      `No se pudo completar la operación (HTTP ${response.status}).`
    );
  }
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit & { skipAuthRedirect?: boolean } = {}
): Promise<T> {
  const { skipAuthRedirect, headers: customHeaders, body, ...rest } = options;
  const headers = new Headers(customHeaders);

  const token = tokenProvider();
  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (body && !(body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(`${BASE_URL}${path}`, {
    ...rest,
    headers,
    body,
  });

  if (!response.ok) {
    if (response.status === 401 && !skipAuthRedirect && unauthorizedHandler) {
      unauthorizedHandler();
    }
    throw await parseError(response);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

export async function apiDownload(
  path: string,
  fallbackFilename: string,
  openInNewTab = false
): Promise<void> {
  const headers = new Headers();
  const token = tokenProvider();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const response = await fetch(`${BASE_URL}${path}`, { headers });
  if (!response.ok) {
    if (response.status === 401 && unauthorizedHandler) {
      unauthorizedHandler();
    }
    throw await parseError(response);
  }

  const blob = await response.blob();
  const cd = response.headers.get('Content-Disposition');
  const match = cd?.match(/filename="?([^";]+)"?/i);
  const filename = match?.[1] || fallbackFilename;

  const url = URL.createObjectURL(blob);
  if (openInNewTab) {
    const opened = window.open(url, '_blank', 'noopener,noreferrer');
    if (opened) {
      setTimeout(() => URL.revokeObjectURL(url), 60_000);
      return;
    }
  }

  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10_000);
}

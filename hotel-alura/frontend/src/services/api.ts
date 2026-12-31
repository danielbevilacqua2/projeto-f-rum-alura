import {
  AuthResponse,
  CriarUsuarioRequest,
  HospedeRequest,
  HospedeResponse,
  ProblemDetail,
  ReservaRequest,
  ReservaResponse,
  UsuarioResponse,
  UsuarioResumo,
} from '../types';

const API_BASE = import.meta.env.VITE_API_URL ?? '/api';
const TOKEN_KEY = 'hotel_alura_token';

export class ApiError extends Error {
  status: number;
  problem?: ProblemDetail;

  constructor(message: string, status: number, problem?: ProblemDetail) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.problem = problem;
  }
}

let unauthorizedHandler: (() => void) | null = null;

export function setUnauthorizedHandler(handler: () => void) {
  unauthorizedHandler = handler;
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers: Record<string, string> = {
    Accept: 'application/json',
    ...(options.headers as Record<string, string>),
  };

  if (options.body && !headers['Content-Type']) {
    headers['Content-Type'] = 'application/json';
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  if (response.status === 204) {
    return undefined as T;
  }

  const contentType = response.headers.get('content-type') ?? '';
  const isJson = contentType.includes('json');
  const body = isJson ? await response.json().catch(() => null) : null;

  if (!response.ok) {
    const problem = (body ?? undefined) as ProblemDetail | undefined;
    if (response.status === 401 && path !== '/auth/login' && unauthorizedHandler) {
      unauthorizedHandler();
    }
    const detailMessage =
      problem?.detail ||
      (problem?.errors ? Object.values(problem.errors).join(' ') : null) ||
      problem?.title ||
      `Erro na requisição (HTTP ${response.status})`;
    throw new ApiError(detailMessage, response.status, problem);
  }

  return body as T;
}

export const authApi = {
  login: (email: string, senha: string) =>
    request<AuthResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, senha }),
    }),
  me: () => request<UsuarioResumo>('/auth/me'),
};

export const usuariosApi = {
  listar: () => request<UsuarioResponse[]>('/usuarios'),
  criar: (payload: CriarUsuarioRequest) =>
    request<UsuarioResponse>('/usuarios', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  alterarStatus: (id: number, ativo: boolean) =>
    request<UsuarioResponse>(`/usuarios/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ ativo }),
    }),
};

export const hospedesApi = {
  listar: (termo = '') => {
    const query = termo.trim() ? `?termo=${encodeURIComponent(termo.trim())}` : '';
    return request<HospedeResponse[]>(`/hospedes${query}`);
  },
  buscarPorId: (id: number) => request<HospedeResponse>(`/hospedes/${id}`),
  criar: (payload: HospedeRequest) =>
    request<HospedeResponse>('/hospedes', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  atualizar: (id: number, payload: HospedeRequest) =>
    request<HospedeResponse>(`/hospedes/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  excluir: (id: number) =>
    request<void>(`/hospedes/${id}`, {
      method: 'DELETE',
    }),
};

export const reservasApi = {
  listar: (termo = '') => {
    const query = termo.trim() ? `?termo=${encodeURIComponent(termo.trim())}` : '';
    return request<ReservaResponse[]>(`/reservas${query}`);
  },
  buscarPorId: (id: number) => request<ReservaResponse>(`/reservas/${id}`),
  criar: (payload: ReservaRequest) =>
    request<ReservaResponse>('/reservas', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  atualizar: (id: number, payload: ReservaRequest) =>
    request<ReservaResponse>(`/reservas/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  excluir: (id: number) =>
    request<void>(`/reservas/${id}`, {
      method: 'DELETE',
    }),
};

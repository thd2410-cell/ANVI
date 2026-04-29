const ACCESS_TOKEN_KEY = 'accessToken';

type FieldErrorDetail = {
  field: string;
  rejectedValue: unknown;
  reason: string;
};

type ApiErrorResponse = {
  success?: boolean;
  code?: string;
  message?: string;
  errors?: FieldErrorDetail[] | null;
};

type RequestOptions = {
  auth?: boolean;
  retryOnUnauthorized?: boolean;
};

export class ApiError extends Error {
  code?: string;
  errors?: FieldErrorDetail[] | null;
  status: number;

  constructor(status: number, response: ApiErrorResponse) {
    const fieldMessage = response.errors?.find((error) => error.reason)?.reason;
    super(fieldMessage ?? response.message ?? '요청 처리 중 오류가 발생했습니다.');
    this.name = 'ApiError';
    this.status = status;
    this.code = response.code;
    this.errors = response.errors;
  }
}

async function apiFetch(path: string, init: RequestInit = {}, options: RequestOptions = {}): Promise<Response> {
  const { auth = true, retryOnUnauthorized = true } = options;
  const headers = new Headers(init.headers);

  if (auth) {
    const accessToken = localStorage.getItem(ACCESS_TOKEN_KEY);
    if (accessToken) {
      headers.set('Authorization', `Bearer ${accessToken}`);
    }
  }

  const response = await fetch(path, {
    ...init,
    headers,
    credentials: 'include'
  });

  if (response.status !== 401 || !auth || !retryOnUnauthorized) {
    return response;
  }

  const refreshed = await refreshAccessToken();
  if (!refreshed) {
    clearAuthStorage();
    return response;
  }

  headers.set('Authorization', `Bearer ${refreshed}`);
  return fetch(path, {
    ...init,
    headers,
    credentials: 'include'
  });
}

async function parseJson(response: Response): Promise<unknown> {
  const contentType = response.headers.get('content-type') ?? '';
  return contentType.includes('application/json') ? response.json() : null;
}

async function refreshAccessToken(): Promise<string | null> {
  const response = await fetch('/api/v1/web/auth/refresh', {
    method: 'POST',
    credentials: 'include'
  });

  if (!response.ok) {
    return null;
  }

  const data = (await parseJson(response)) as Partial<TokenResponse> | null;
  if (!data?.accessToken) {
    return null;
  }

  localStorage.setItem(ACCESS_TOKEN_KEY, data.accessToken);
  return data.accessToken;
}

function clearAuthStorage() {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem('proctorId');
  localStorage.removeItem('proctorName');
}

export async function postJson<TResponse, TBody>(path: string, body: TBody, options?: RequestOptions): Promise<TResponse> {
  const response = await apiFetch(
    path,
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(body)
    },
    options
  );

  const data = await parseJson(response);

  if (!response.ok) {
    throw new ApiError(response.status, (data ?? {}) as ApiErrorResponse);
  }

  return data as TResponse;
}

export type SignUpRequest = {
  email: string;
  password: string;
  name: string;
  phone: string;
  organization: string;
};

export type SignUpResponse = {
  proctorId: number;
  email: string;
  name: string;
};

export function signUp(payload: SignUpRequest) {
  return postJson<SignUpResponse, SignUpRequest>('/api/v1/web/auth/signup', payload, { auth: false });
}

export type LoginRequest = {
  email: string;
  password: string;
};

export type LoginResponse = {
  accessToken: string;
  proctorId: number;
  name: string;
  admin: boolean;
};

export type TokenResponse = {
  accessToken: string;
};

export type MessageResponse = {
  message: string;
};

export type SendPasswordResetCodeRequest = {
  email: string;
};

export type ResetPasswordRequest = {
  email: string;
  code: string;
  newPassword: string;
  newPasswordConfirm: string;
};

export function login(payload: LoginRequest) {
  return postJson<LoginResponse, LoginRequest>('/api/v1/web/auth/login', payload, { auth: false });
}

export function sendPasswordResetCode(payload: SendPasswordResetCodeRequest) {
  return postJson<MessageResponse, SendPasswordResetCodeRequest>('/api/v1/web/auth/password/send-code', payload, { auth: false });
}

export function resetPassword(payload: ResetPasswordRequest) {
  return postJson<MessageResponse, ResetPasswordRequest>('/api/v1/web/auth/password/reset', payload, { auth: false });
}

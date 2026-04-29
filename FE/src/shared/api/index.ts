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

export async function postJson<TResponse, TBody>(path: string, body: TBody): Promise<TResponse> {
  const response = await fetch(path, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    credentials: 'include',
    body: JSON.stringify(body)
  });

  const contentType = response.headers.get('content-type') ?? '';
  const data = contentType.includes('application/json') ? await response.json() : null;

  if (!response.ok) {
    throw new ApiError(response.status, data ?? {});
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
  return postJson<SignUpResponse, SignUpRequest>('/api/v1/web/auth/signup', payload);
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

export function login(payload: LoginRequest) {
  return postJson<LoginResponse, LoginRequest>('/api/v1/web/auth/login', payload);
}

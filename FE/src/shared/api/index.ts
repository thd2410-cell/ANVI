const ACCESS_TOKEN_KEY = 'accessToken';
export const AUTH_EXPIRED_EVENT = 'anvi:auth-expired';
const AUTH_EXPIRED_RESPONSE: ApiErrorResponse = {
  success: false,
  code: 'AUTH-001',
  message: '인증이 만료되었습니다. 다시 로그인해 주세요.',
  errors: null
};

let refreshAccessTokenPromise: Promise<string | null> | null = null;
let authFailureTriggered = false;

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

type ApiSuccessResponse<T> = {
  success: boolean;
  code: string;
  message: string;
  data: T;
  errors?: FieldErrorDetail[] | null;
};

type ApiWrappedOrRaw<T> = ApiSuccessResponse<T> | T;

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

  if (auth && authFailureTriggered) {
    return createAuthFailureResponse();
  }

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
    return authFailureTriggered ? createAuthFailureResponse() : response;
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

async function requestJson<TResponse>(path: string, init: RequestInit = {}, options: RequestOptions = {}): Promise<TResponse> {
  const response = await apiFetch(path, init, options);
  const data = await parseJson(response);

  if (!response.ok) {
    throw new ApiError(response.status, (data ?? {}) as ApiErrorResponse);
  }

  return (data as ApiSuccessResponse<TResponse>).data;
}

async function refreshAccessToken(): Promise<string | null> {
  if (authFailureTriggered) {
    return null;
  }

  refreshAccessTokenPromise ??= requestRefreshAccessToken().finally(() => {
    refreshAccessTokenPromise = null;
  });

  return refreshAccessTokenPromise;
}

async function requestRefreshAccessToken(): Promise<string | null> {
  try {
    const response = await fetch('/api/v1/web/auth/refresh', {
      method: 'POST',
      credentials: 'include'
    });

    if (response.status === 401) {
      handleAuthFailure();
      return null;
    }

    if (!response.ok) {
      return null;
    }

    const responseBody = (await parseJson(response)) as ApiWrappedOrRaw<TokenResponse> | null;
    const token = unwrapApiData(responseBody)?.accessToken;
    if (!token) {
      return null;
    }

    authFailureTriggered = false;
    localStorage.setItem(ACCESS_TOKEN_KEY, token);
    return token;
  } catch {
    return null;
  }
}

function clearAuthStorage() {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem('proctorId');
  localStorage.removeItem('proctorName');
}

function createAuthFailureResponse() {
  return new Response(JSON.stringify(AUTH_EXPIRED_RESPONSE), {
    status: 401,
    headers: {
      'Content-Type': 'application/json'
    }
  });
}

function handleAuthFailure() {
  authFailureTriggered = true;
  clearAuthStorage();
  redirectToLogin();
}

function restoreAuthSession() {
  authFailureTriggered = false;
  refreshAccessTokenPromise = null;
}

function redirectToLogin() {
  if (typeof window === 'undefined') {
    return;
  }

  window.dispatchEvent(new CustomEvent(AUTH_EXPIRED_EVENT));
}

function unwrapApiData<TResponse>(body: ApiWrappedOrRaw<TResponse> | null): TResponse | null {
  if (!body) {
    return null;
  }

  if (typeof body === 'object' && 'data' in body) {
    return (body as ApiSuccessResponse<TResponse>).data;
  }

  return body as TResponse;
}

export function postJson<TResponse, TBody>(path: string, body: TBody, options?: RequestOptions): Promise<TResponse> {
  return requestJson<TResponse>(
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
}

export function getJson<TResponse>(path: string, options?: RequestOptions): Promise<TResponse> {
  return requestJson<TResponse>(
    path,
    {
      method: 'GET'
    },
    options
  );
}

export function patchJson<TResponse, TBody>(path: string, body: TBody, options?: RequestOptions): Promise<TResponse> {
  return requestJson<TResponse>(
    path,
    {
      method: 'PATCH',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(body)
    },
    options
  );
}

export function deleteJson<TResponse>(path: string, options?: RequestOptions): Promise<TResponse> {
  return requestJson<TResponse>(
    path,
    {
      method: 'DELETE'
    },
    options
  );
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

export async function login(payload: LoginRequest) {
  const response = await postJson<LoginResponse, LoginRequest>('/api/v1/web/auth/login', payload, { auth: false });
  restoreAuthSession();
  return response;
}

export function sendPasswordResetCode(payload: SendPasswordResetCodeRequest) {
  return postJson<MessageResponse, SendPasswordResetCodeRequest>('/api/v1/web/auth/password/send-code', payload, { auth: false });
}

export function resetPassword(payload: ResetPasswordRequest) {
  return postJson<MessageResponse, ResetPasswordRequest>('/api/v1/web/auth/password/reset', payload, { auth: false });
}

export type ProctorMeResponse = {
  proctorId: number;
  email: string;
  name: string;
  phone: string | null;
  organization: string | null;
  admin: boolean;
  lastLoginAt: string | null;
};

export function getMe() {
  return getJson<ProctorMeResponse>('/api/v1/web/proctor/me');
}

export type UpdateMeRequest = {
  name: string;
  phone: string;
  organization: string;
};

export type UpdateMeResponse = {
  proctorId: number;
  modifiedAt: string;
};

export function updateMe(payload: UpdateMeRequest) {
  return patchJson<UpdateMeResponse, UpdateMeRequest>('/api/v1/web/proctor/me', payload);
}

export type ChangePasswordRequest = {
  currentPassword: string;
  newPassword: string;
};

export type ChangePasswordResponse = {
  message: string;
};

export function changePassword(payload: ChangePasswordRequest) {
  return patchJson<ChangePasswordResponse, ChangePasswordRequest>('/api/v1/web/proctor/me/password', payload);
}

export type SendWithdrawalCodeResponse = {
  message: string;
};

export function sendWithdrawalCode() {
  return postJson<SendWithdrawalCodeResponse, Record<string, never>>('/api/v1/web/proctor/me/withdraw/send-code', {});
}

export type WithdrawRequest = {
  code: string;
  currentPassword: string;
};

export type WithdrawResponse = {
  message: string;
};

export function withdraw(payload: WithdrawRequest) {
  return postJson<WithdrawResponse, WithdrawRequest>('/api/v1/web/proctor/me/withdraw', payload);
}

export type LogoutResponse = {
  message: string;
};

export function logout() {
  return postJson<LogoutResponse, Record<string, never>>('/api/v1/web/auth/logout', {});
}

export type DeleteExamResponse = {
  message: string;
};

export type DetectionTypeValue = 'SUSPICIOUS' | 'CHEATING';

export type ExamStatusValue = 'SCHEDULED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type ExamStatusCodeValue = 'EXM_SCH' | 'EXM_PRG' | 'EXM_CMP' | 'EXM_CAN';

export type ExamInfoResponse = {
  examId: number;
  title: string;
  admissionStartAt?: string | null;
  scheduledStart: string;
  scheduledEnd: string;
  currentStatus: ExamStatusValue;
  examineeCount: number;
};

export type ExamCursorListResponse = {
  items: ExamInfoResponse[];
  nextCursor: string | null;
  hasNext: boolean;
};

export type ExamCalendarItemResponse = {
  date: string;
  currentStatus: ExamStatusValue;
};

export type ExamCalendarResponse = {
  yearMonth: string;
  items: ExamCalendarItemResponse[];
};

export type ExamListResponse = {
  totalElements: number;
  totalPages: number;
  isLast: boolean;
  exams: ExamInfoResponse[];
};

export type ExamDashboardResponse = {
  exam: {
    examId: number;
    title: string;
    scheduledStart: string;
    scheduledEnd: string;
    currentStatus: ExamStatusValue;
  };
  examineeCounts: {
    total: number;
    registered: number;
    connected: number;
    completed: number;
    absent: number;
    disconnected: number;
  };
  detectionCounts: {
    total: number;
    cheating: number;
    suspicious: number;
    pending: number;
    confirmed: number;
    falsePositive: number;
  };
};

export type ChangeExamStatusRequest = {
  code: ExamStatusCodeValue;
};

export type ChangeExamStatusResponse = {
  examId: number;
  statusCode: ExamStatusCodeValue;
  changedAt: string;
};

export type DispatchExamReportResponse = {
  examId: number;
  dispatchedCount: number;
  startedAt: string;
};

export type ExamStatusHistoryItemResponse = {
  examStatusId: number;
  code: ExamStatusCodeValue;
  changedAt: string;
};

export type ExamStatusHistoryResponse = {
  statusHistory: ExamStatusHistoryItemResponse[];
};

export type ExamDetailResponse = {
  examId: number;
  title: string;
  description: string | null;
  accessUrl: string | null;
  admissionStartAt: string | null;
  scheduledStart: string;
  scheduledEnd: string;
  durationMinutes: number;
  maxExaminees: number;
  currentStatus: ExamStatusValue;
  createdAt: string;
  updatedAt: string | null;
};

export type CreateExamExamineeRequest = {
  name: string;
  email: string;
};

export type ExamExamineeInfoResponse = {
  examineeId: number;
  name: string;
  email: string;
  currentStatus: string;
  deviceConnectionStatus?: string | null;
  precheckDone: boolean;
  detectionStats: {
    cheating: number;
    suspicious: number;
  };
};

export type ExamExamineeListResponse = {
  totalElements: number;
  totalPages: number;
  isLast: boolean;
  examinees: ExamExamineeInfoResponse[];
};

export type ExamineeDeviceInfoResponse = {
  deviceModel: string | null;
  osVersion: string | null;
  appVersion: string | null;
  aiDelegate: string | null;
  deviceInfo: string | null;
  lastHeartbeat: string | null;
};

export type ExamineePrecheckInfoResponse = {
  identityVerified: boolean | null;
  environmentVerified: boolean | null;
  cameraPositionVerified: boolean | null;
  batteryOptimizationOff: boolean | null;
  allPassed: boolean | null;
};

export type ExamineeDetailResponse = {
  examineeId: number;
  name: string;
  email: string;
  currentStatus: string;
  device: ExamineeDeviceInfoResponse | null;
  precheck: ExamineePrecheckInfoResponse | null;
};

export type ExamineeDashboardResponse = {
  examinee: {
    examineeId: number;
    name: string;
    currentStatus: string;
    connectedAt: string | null;
    deviceConnectionStatus: string | null;
  };
  exam: {
    examId: number;
    title: string;
    scheduledStart: string;
    scheduledEnd: string;
    currentStatus: ExamStatusValue | string;
  };
  detectionStats: {
    total: number;
    byType: {
      cheating: number;
      suspicious: number;
    };
    byVerdict: {
      pending: number;
      confirmed: number;
      falsePositive: number;
    };
    byVlmScenario: Array<{
      code: string;
      count: number;
    }>;
  };
};

export type ExamineeStatusHistoryItemResponse = {
  examineeStatusId: number;
  code: string;
  changedAt: string;
};

export type ExamineeStatusHistoryResponse = {
  statusHistory: ExamineeStatusHistoryItemResponse[];
};

export type UpdateExamExamineeRequest = {
  name: string;
  email: string;
};

export type UpdateExamExamineeResponse = {
  examineeId: number;
  modifiedAt: string;
};

export type DeleteExamExamineeResponse = {
  message: string;
};

export type ReissueExamExamineePinResponse = {
  examineeId: number;
  pinCode: string;
  createdAt: string;
};

export type CreateExamRequest = {
  title: string;
  description: string | null;
  admissionStartAt: string;
  scheduledStart: string;
  scheduledEnd: string;
  durationMinutes: number;
  maxExaminees: number;
  examinees?: CreateExamExamineeRequest[];
};

export type CreateExamExamineeResponse = {
  examineeId: number;
  name: string;
  pinCode: string;
  createdAt: string;
};

export type CreateExamExamineeFailure = {
  index: number;
  name: string;
  email: string;
  errorCode: string;
  message: string;
};

export type CreateExamResponse = {
  examId: number;
  title: string;
  accessUrl: string;
  createdAt: string;
  examinees: CreateExamExamineeResponse[] | null;
  examineeFailures: CreateExamExamineeFailure[] | null;
};

// POST /api/v1/web/exam: 새 시험 생성 API
export function createExam(payload: CreateExamRequest) {
  return postJson<CreateExamResponse, CreateExamRequest>('/api/v1/web/exam', payload);
}

export type UpdateExamRequest = {
  title: string;
  description: string | null;
  admissionStartAt: string;
  scheduledStart: string;
  scheduledEnd: string;
  durationMinutes: number;
  maxExaminees: number;
};

export type UpdateExamResponse = {
  examId: number;
  modifiedAt: string;
};

export function updateExam(examId: number | string, payload: UpdateExamRequest) {
  return patchJson<UpdateExamResponse, UpdateExamRequest>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}`, payload);
}

export function getExamDetail(examId: number | string) {
  return getJson<ExamDetailResponse>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}`);
}

export function getExamExaminees(examId: number | string, params?: { page?: number; size?: number }) {
  const searchParams = new URLSearchParams();
  if (params?.page !== undefined) {
    searchParams.set('page', String(params.page));
  }
  if (params?.size !== undefined) {
    searchParams.set('size', String(params.size));
  }

  const query = searchParams.toString();
  return getJson<ExamExamineeListResponse>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}/examinee${query ? `?${query}` : ''}`);
}

export function registerExamExaminee(examId: number | string, payload: CreateExamExamineeRequest) {
  return postJson<CreateExamExamineeResponse, CreateExamExamineeRequest>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}/examinee`, payload);
}

export function updateExamExaminee(examineeId: number | string, payload: UpdateExamExamineeRequest) {
  return patchJson<UpdateExamExamineeResponse, UpdateExamExamineeRequest>(`/api/v1/web/examinee/${encodeURIComponent(String(examineeId))}`, payload);
}

export function reissueExamExamineePin(examineeId: number | string) {
  return postJson<ReissueExamExamineePinResponse, Record<string, never>>(`/api/v1/web/examinee/${encodeURIComponent(String(examineeId))}/pin`, {});
}

export function deleteExamExaminee(examineeId: number | string) {
  return deleteJson<DeleteExamExamineeResponse>(`/api/v1/web/examinee/${encodeURIComponent(String(examineeId))}`);
}

export function getExamineeDashboard(examineeId: number | string) {
  return getJson<ExamineeDashboardResponse>(`/api/v1/web/examinee/${encodeURIComponent(String(examineeId))}/dashboard`);
}

export function getExamineeDetail(examineeId: number | string) {
  return getJson<ExamineeDetailResponse>(`/api/v1/web/examinee/${encodeURIComponent(String(examineeId))}`);
}

export function getExamineeStatusHistory(examineeId: number | string) {
  return getJson<ExamineeStatusHistoryResponse>(`/api/v1/web/examinee/${encodeURIComponent(String(examineeId))}/status/history`);
}

export function getExamCursorList(params?: {
  status?: ExamStatusValue[];
  cursor?: string | null;
  limit?: number;
}) {
  const searchParams = new URLSearchParams();
  for (const status of params?.status ?? []) {
    searchParams.append('status', status);
  }
  if (params?.cursor) {
    searchParams.set('cursor', params.cursor);
  }
  if (params?.limit) {
    searchParams.set('limit', String(params.limit));
  }

  const query = searchParams.toString();
  return getJson<ExamCursorListResponse>(`/api/v1/web/exam${query ? `?${query}` : ''}`);
}

export function getExamCalendar(yearMonth: string) {
  const searchParams = new URLSearchParams({ yearMonth });
  return getJson<ExamCalendarResponse>(`/api/v1/web/exam/calendar?${searchParams.toString()}`);
}

export function getExamsByDate(params: { date: string; page?: number; size?: number }) {
  const searchParams = new URLSearchParams({ date: params.date });
  if (params.page !== undefined) {
    searchParams.set('page', String(params.page));
  }
  if (params.size !== undefined) {
    searchParams.set('size', String(params.size));
  }

  return getJson<ExamListResponse>(`/api/v1/web/exam/by-date?${searchParams.toString()}`);
}

export function deleteExam(examId: number | string) {
  return deleteJson<DeleteExamResponse>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}`);
}

export function changeExamStatus(examId: number | string, code: ExamStatusCodeValue) {
  return postJson<ChangeExamStatusResponse, ChangeExamStatusRequest>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}/status`, { code });
}

export function dispatchExamReport(examId: number | string) {
  return postJson<DispatchExamReportResponse, Record<string, never>>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}/report`, {});
}

export function getExamStatusHistory(examId: number | string) {
  return getJson<ExamStatusHistoryResponse>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}/status/history`);
}

export function getExamDashboard(examId: number | string) {
  return getJson<ExamDashboardResponse>(`/api/v1/web/exam/${encodeURIComponent(String(examId))}/dashboard`);
}

export type DetectionLogInfoResponse = {
  logId: number;
  examineeId: number;
  detectedAt: string;
  detectionType: DetectionTypeValue;
  vlmScenario: string;
  vlmResult?: string | null;
  rawInference?: string | null;
  confidence: number | string | null;
  imageUrl: string | null;
  verdict: boolean | null;
};

export type DetectionLogListResponse = {
  totalElements: number;
  totalPages: number;
  isLast?: boolean;
  last?: boolean;
  logs: DetectionLogInfoResponse[];
};

export type DetectionLogDetailResponse = DetectionLogInfoResponse & {
  vlmResult: string | null;
  rawInference: string | null;
  createdAt: string;
};

export type DetectionLogVerdictUpdatedResponse = {
  logId: number;
  verdict: boolean;
  modifiedAt: string;
};

export type DetectionLogStatusHistoryItemResponse = {
  detectionStatusId: number;
  code: string;
  changedAt: string;
};

export type DetectionLogStatusHistoryResponse = {
  statusHistory: DetectionLogStatusHistoryItemResponse[];
};

export function getDetectionLogs(params?: {
  examineeId?: number | string;
  examId?: number | string;
  detectionType?: DetectionTypeValue;
  verdict?: 'pending' | 'confirmed' | 'falsePositive';
  page?: number;
  size?: number;
}) {
  const searchParams = new URLSearchParams();
  if (params?.examineeId !== undefined) {
    searchParams.set('examineeId', String(params.examineeId));
  }
  if (params?.examId !== undefined) {
    searchParams.set('examId', String(params.examId));
  }
  if (params?.detectionType !== undefined) {
    searchParams.set('detectionType', params.detectionType);
  }
  if (params?.verdict !== undefined) {
    searchParams.set('verdict', String(params.verdict));
  }
  if (params?.page !== undefined) {
    searchParams.set('page', String(params.page));
  }
  if (params?.size !== undefined) {
    searchParams.set('size', String(params.size));
  }

  const query = searchParams.toString();
  return getJson<DetectionLogListResponse>(`/api/v1/web/detection-log${query ? `?${query}` : ''}`);
}

export function getDetectionLogDetail(logId: number | string) {
  return getJson<DetectionLogDetailResponse>(`/api/v1/web/detection-log/${encodeURIComponent(String(logId))}`);
}

export function updateDetectionLogVerdict(logId: number | string, verdict: boolean) {
  return patchJson<DetectionLogVerdictUpdatedResponse, { verdict: boolean }>(`/api/v1/web/detection-log/${encodeURIComponent(String(logId))}/verdict`, { verdict });
}

export function getDetectionLogStatusHistory(logId: number | string) {
  return getJson<DetectionLogStatusHistoryResponse>(`/api/v1/web/detection-log/${encodeURIComponent(String(logId))}/status/history`);
}

export type ExamSseEventType =
  | 'CONNECTED'
  | 'EXAMINEE_CONNECTED'
  | 'EXAMINEE_DISCONNECTED'
  | 'EXAMINEE_PAUSED'
  | 'DETECTION_ALERT'
  | string;

export type ExamSsePayload = {
  type?: ExamSseEventType;
  examId?: number;
  examineeId?: number;
  deviceId?: number;
  logId?: number;
  detectionType?: DetectionTypeValue;
  confidence?: number | string;
  serverTime?: string;
  message?: string;
  [key: string]: unknown;
};

export type ExamSseEvent = {
  event: ExamSseEventType;
  data: ExamSsePayload;
  raw: string;
};

export type ExamEventStreamOptions = {
  onOpen?: () => void;
  onEvent: (event: ExamSseEvent) => void;
  onError?: (error: unknown) => void;
};

const SSE_RECONNECT_DELAY_MS = 2_500;

export function subscribeExamEvents(examId: number | string, options: ExamEventStreamOptions): () => void {
  const controller = new AbortController();
  let closed = false;
  let reconnectTimer: number | null = null;

  const clearReconnectTimer = () => {
    if (reconnectTimer !== null) {
      window.clearTimeout(reconnectTimer);
      reconnectTimer = null;
    }
  };

  const scheduleReconnect = () => {
    if (closed || authFailureTriggered) {
      return;
    }

    clearReconnectTimer();
    reconnectTimer = window.setTimeout(() => {
      void connect(false);
    }, SSE_RECONNECT_DELAY_MS);
  };

  const connect = async (retriedAfterRefresh: boolean) => {
    try {
      const headers = new Headers({ Accept: 'text/event-stream' });
      const accessToken = localStorage.getItem(ACCESS_TOKEN_KEY);
      if (accessToken) {
        headers.set('Authorization', `Bearer ${accessToken}`);
      }

      const response = await fetch(`/api/v1/web/exam/${encodeURIComponent(String(examId))}/events`, {
        method: 'GET',
        headers,
        credentials: 'include',
        signal: controller.signal
      });

      if (response.status === 401 && !retriedAfterRefresh) {
        const refreshed = await refreshAccessToken();
        if (refreshed) {
          await connect(true);
          return;
        }

        if (authFailureTriggered) {
          closed = true;
          return;
        }
      }

      if (!response.ok || !response.body) {
        throw new ApiError(response.status, ((await parseJson(response)) ?? {}) as ApiErrorResponse);
      }

      options.onOpen?.();
      await readSseStream(response.body, options.onEvent);
      scheduleReconnect();
    } catch (error) {
      if (closed || authFailureTriggered || (error instanceof DOMException && error.name === 'AbortError')) {
        return;
      }

      options.onError?.(error);
      scheduleReconnect();
    }
  };

  void connect(false);

  return () => {
    closed = true;
    clearReconnectTimer();
    controller.abort();
  };
}

async function readSseStream(stream: ReadableStream<Uint8Array>, onEvent: (event: ExamSseEvent) => void) {
  const reader = stream.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  let eventName = 'message';
  let dataLines: string[] = [];

  const dispatchEvent = () => {
    if (dataLines.length === 0) {
      eventName = 'message';
      return;
    }

    const raw = dataLines.join('\n');
    let parsed: ExamSsePayload;

    try {
      parsed = JSON.parse(raw) as ExamSsePayload;
    } catch {
      parsed = { message: raw };
    }

    onEvent({
      event: parsed.type ?? eventName,
      data: parsed,
      raw
    });

    eventName = 'message';
    dataLines = [];
  };

  const processLine = (line: string) => {
    const normalizedLine = line.endsWith('\r') ? line.slice(0, -1) : line;

    if (normalizedLine === '') {
      dispatchEvent();
      return;
    }

    if (normalizedLine.startsWith(':')) {
      return;
    }

    const separatorIndex = normalizedLine.indexOf(':');
    const field = separatorIndex === -1 ? normalizedLine : normalizedLine.slice(0, separatorIndex);
    const value = separatorIndex === -1 ? '' : normalizedLine.slice(separatorIndex + 1).replace(/^ /, '');

    if (field === 'event') {
      eventName = value || 'message';
    } else if (field === 'data') {
      dataLines.push(value);
    }
  };

  while (true) {
    const { value, done } = await reader.read();
    if (done) {
      break;
    }

    buffer += decoder.decode(value, { stream: true });

    let lineBreakIndex = buffer.indexOf('\n');
    while (lineBreakIndex !== -1) {
      processLine(buffer.slice(0, lineBreakIndex));
      buffer = buffer.slice(lineBreakIndex + 1);
      lineBreakIndex = buffer.indexOf('\n');
    }
  }

  buffer += decoder.decode();
  if (buffer) {
    processLine(buffer);
  }
}

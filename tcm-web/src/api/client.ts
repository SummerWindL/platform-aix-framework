import { clearSession, getToken, type TcmRole, type TcmSession } from '../auth/session';
import type {
  ApiEnvelope,
  ConsultationListParams,
  IntakeTemplate,
  KnowledgeCard,
  KnowledgeDetail,
  KnowledgeSearchParams,
  KnowledgeSearchResult,
  KnowledgeSource,
  TcmCategoryDetail,
  TcmCategoryNode,
  TcmConsultationDetail,
  TcmConsultationPage,
  TcmConsultationRequest,
  TcmModuleStats,
  TcmRoleOption,
  TcmUserSummary,
} from './types';

const API_BASE = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/+$/, '');
const API_PREFIX = API_BASE + '/api/tcm/consultation';

export class ApiError extends Error {
  readonly code: number;
  readonly timestamp?: number;

  constructor(code: number, message: string, timestamp?: number) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
    this.timestamp = timestamp;
  }
}

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message || '请求失败，请稍后重试';
  }
  if (error instanceof Error) {
    return error.message;
  }
  return '发生未知错误，请稍后重试';
}

type QueryValue = string | number | null | undefined;

function buildQuery(params: Record<string, QueryValue>): string {
  const query = new URLSearchParams();
  Object.keys(params).forEach((key) => {
    const value = params[key];
    if (value !== undefined && value !== null && value !== '') {
      query.set(key, String(value));
    }
  });
  const text = query.toString();
  return text ? '?' + text : '';
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set('Accept', 'application/json');
  if (init.body !== undefined) {
    headers.set('Content-Type', 'application/json');
  }
  const token = getToken();
  if (token) {
    headers.set('Authorization', 'Bearer ' + token);
  }

  const controller = new AbortController();
  const callerSignal = init.signal ?? undefined;
  const onAbort = () => controller.abort();
  if (callerSignal) {
    if (callerSignal.aborted) controller.abort();
    else callerSignal.addEventListener('abort', onAbort, { once: true });
  }
  const timeoutId = setTimeout(() => controller.abort(), 15_000);

  let response: Response;
  try {
    response = await fetch(API_PREFIX + path, { ...init, headers, signal: controller.signal });
  } catch (error) {
    if (controller.signal.aborted) {
      if (callerSignal?.aborted) throw error;
      throw new ApiError(0, '问诊服务响应超时，请稍后重试');
    }
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw error;
    }
    throw new ApiError(0, '无法连接问诊服务，请确认本地后端已启动');
  } finally {
    clearTimeout(timeoutId);
    callerSignal?.removeEventListener('abort', onAbort);
  }

  let envelope: ApiEnvelope<T> | null = null;
  let rawText = '';
  try {
    rawText = await response.text();
    envelope = rawText ? (JSON.parse(rawText) as ApiEnvelope<T>) : null;
  } catch {
    envelope = null;
  }

  if (!envelope) {
    throw new ApiError(
      response.status || 500,
      '问诊服务返回了无法解析的响应（HTTP ' + response.status + '）',
    );
  }
  if (!response.ok || envelope.code !== 200) {
    if (response.status === 401 || envelope.code === 401) {
      clearSession();
      window.dispatchEvent(new Event('tcm-auth-expired'));
    }
    throw new ApiError(
      envelope.code || response.status,
      envelope.message || '请求失败',
      envelope.timestamp,
    );
  }
  return envelope.data;
}

export function getStats(signal?: AbortSignal): Promise<TcmModuleStats> {
  return request<TcmModuleStats>('/stats', { signal });
}

export function getCategories(signal?: AbortSignal): Promise<TcmCategoryNode[]> {
  return request<TcmCategoryNode[]>('/categories', { signal });
}

export function getCategoryDetail(id: number, signal?: AbortSignal): Promise<TcmCategoryDetail> {
  return request<TcmCategoryDetail>('/categories/' + id, { signal });
}

export function getTemplate(signal?: AbortSignal): Promise<IntakeTemplate> {
  return request<IntakeTemplate>('/template', { signal });
}

export function searchKnowledge(
  params: KnowledgeSearchParams,
  signal?: AbortSignal,
): Promise<KnowledgeSearchResult> {
  const query = buildQuery({
    source: params.source,
    keyword: params.keyword,
    categoryId: params.categoryId,
    pageNum: params.pageNum,
    pageSize: params.pageSize,
  });
  return request<KnowledgeSearchResult>('/knowledge' + query, { signal });
}

export function getKnowledgeDetail(
  source: KnowledgeSource,
  id: number,
  signal?: AbortSignal,
): Promise<KnowledgeDetail> {
  return request<KnowledgeDetail>('/knowledge/' + source + '/' + id, { signal });
}

export function getRelated(
  source: KnowledgeSource,
  id: number,
  limit = 5,
  signal?: AbortSignal,
): Promise<KnowledgeCard[]> {
  return request<KnowledgeCard[]>(
    '/knowledge/' + source + '/' + id + '/related' + buildQuery({ limit }),
    { signal },
  );
}

export function getSameName(
  source: KnowledgeSource,
  id: number,
  limit = 5,
  signal?: AbortSignal,
): Promise<KnowledgeCard[]> {
  return request<KnowledgeCard[]>(
    '/knowledge/' + source + '/' + id + '/same-name' + buildQuery({ limit }),
    { signal },
  );
}

export function createConsultation(
  payload: TcmConsultationRequest,
): Promise<TcmConsultationDetail> {
  return request<TcmConsultationDetail>('/sessions', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listConsultations(
  params: ConsultationListParams,
  signal?: AbortSignal,
): Promise<TcmConsultationPage> {
  const query = buildQuery({
    status: params.status,
    keyword: params.keyword,
    pageNum: params.pageNum,
    pageSize: params.pageSize,
    all: params.all ? 'true' : undefined,
  });
  return request<TcmConsultationPage>('/sessions' + query, { signal });
}

export function getConsultation(
  id: number,
  signal?: AbortSignal,
): Promise<TcmConsultationDetail> {
  return request<TcmConsultationDetail>('/sessions/' + id, { signal });
}

export function updateIntake(
  id: number,
  payload: TcmConsultationRequest,
): Promise<TcmConsultationDetail> {
  return request<TcmConsultationDetail>('/sessions/' + id + '/intake', {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function reanalyzeConsultation(id: number): Promise<TcmConsultationDetail> {
  return request<TcmConsultationDetail>('/sessions/' + id + '/reanalyze', {
    method: 'POST',
  });
}

export function completeConsultation(id: number): Promise<TcmConsultationDetail> {
  return request<TcmConsultationDetail>('/sessions/' + id + '/complete', {
    method: 'POST',
  });
}

export function deleteConsultation(id: number): Promise<string> {
  return request<string>('/sessions/' + id, { method: 'DELETE' });
}
/** TCM 自己的登录入口（不经 API_PREFIX） */
export async function loginTcm(email: string, password: string): Promise<TcmSession> {
  let response: Response;
  try {
    response = await fetch(API_BASE + '/api/tcm/auth/login', {
      method: 'POST',
      headers: { Accept: 'application/json', 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password }),
    });
  } catch {
    throw new ApiError(0, '无法连接问诊服务，请稍后重试');
  }
  let envelope: ApiEnvelope<TcmSession> | null = null;
  try {
    const raw = await response.text();
    envelope = raw ? (JSON.parse(raw) as ApiEnvelope<TcmSession>) : null;
  } catch {
    envelope = null;
  }
  if (!envelope) {
    throw new ApiError(response.status || 500, '登录服务返回了无法解析的响应');
  }
  if (!response.ok || envelope.code !== 200 || !envelope.data?.token) {
    throw new ApiError(envelope.code || response.status, envelope.message || '登录失败', envelope.timestamp);
  }
  return envelope.data;
}

export function listTcmUsers(signal?: AbortSignal): Promise<TcmUserSummary[]> {
  return request<TcmUserSummary[]>('/admin/users', { signal });
}

export function updateTcmUserRole(
  userId: string,
  role: TcmRole,
): Promise<TcmUserSummary> {
  return request<TcmUserSummary>('/admin/users/' + encodeURIComponent(userId) + '/role', {
    method: 'PUT',
    body: JSON.stringify({ role }),
  });
}

export function listTcmRoleOptions(): Promise<TcmRoleOption[]> {
  return Promise.resolve([
    { role: 'USER', label: '普通用户', permissions: 'account:self,timeline:self,tcm:consult' },
    { role: 'CLINICIAN', label: '临床医师', permissions: 'tcm:consult,tcm:view_all' },
    { role: 'REVIEWER', label: '质控审阅', permissions: 'tcm:consult,tcm:view_all,tcm:review' },
    { role: 'ADMIN', label: '管理员', permissions: '*' },
  ]);
}
async function authRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set('Accept', 'application/json');
  if (init.body !== undefined) headers.set('Content-Type', 'application/json');
  const token = getToken();
  if (token) headers.set('Authorization', 'Bearer ' + token);
  let response: Response;
  try {
    response = await fetch(API_BASE + path, { ...init, headers });
  } catch {
    throw new ApiError(0, '无法连接问诊服务，请稍后重试');
  }
  let envelope: ApiEnvelope<T> | null = null;
  try {
    const raw = await response.text();
    envelope = raw ? (JSON.parse(raw) as ApiEnvelope<T>) : null;
  } catch {
    envelope = null;
  }
  if (!envelope) throw new ApiError(response.status || 500, '服务返回了无法解析的响应');
  if (!response.ok || envelope.code !== 200) {
    if (response.status === 401 || envelope.code === 401) {
      clearSession();
      window.dispatchEvent(new Event('tcm-auth-expired'));
    }
    throw new ApiError(envelope.code || response.status, envelope.message || '请求失败', envelope.timestamp);
  }
  return envelope.data;
}

export function registerTcm(email: string, displayName: string, password: string): Promise<TcmSession> {
  return authRequest<TcmSession>('/api/tcm/auth/register', {
    method: 'POST',
    body: JSON.stringify({ email, displayName, password }),
  });
}

export function logoutTcm(): Promise<string> {
  return authRequest<string>('/api/tcm/auth/logout', { method: 'POST' });
}

export function changeTcmPassword(oldPassword: string, newPassword: string): Promise<string> {
  return authRequest<string>('/api/tcm/auth/change-password', {
    method: 'POST',
    body: JSON.stringify({ oldPassword, newPassword }),
  });
}

export function setTcmUserEnabled(userId: string, enabled: boolean): Promise<TcmUserSummary> {
  return request<TcmUserSummary>('/admin/users/' + encodeURIComponent(userId) + '/enabled', {
    method: 'PUT',
    body: JSON.stringify({ enabled }),
  });
}

export function resetTcmUserPassword(userId: string, newPassword: string): Promise<string> {
  return request<string>('/admin/users/' + encodeURIComponent(userId) + '/reset-password', {
    method: 'POST',
    body: JSON.stringify({ newPassword }),
  });
}
export function deleteTcmUser(userId: string): Promise<string> {
  return request<string>('/admin/users/' + encodeURIComponent(userId), { method: 'DELETE' });
}

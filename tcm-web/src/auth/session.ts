export type TcmRole = 'USER' | 'CLINICIAN' | 'REVIEWER' | 'ADMIN';
const ROLES: TcmRole[] = ['USER', 'CLINICIAN', 'REVIEWER', 'ADMIN'];

export interface TcmSession {
  token: string;
  userId: string;
  email: string;
  userName: string;
  role: TcmRole;
  expireTime: number;
}

const STORAGE_KEY = 'qihuang-tcm-session-v1';

export function readSession(): TcmSession | null {
  if (typeof window === 'undefined') return null;
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<TcmSession>;
    if (!parsed.token || !parsed.userId) return null;
    return {
      token: parsed.token,
      userId: parsed.userId,
      email: parsed.email ?? '',
      userName: parsed.userName ?? '',
      role: ROLES.includes(parsed.role as TcmRole) ? (parsed.role as TcmRole) : 'USER',
      expireTime: Number(parsed.expireTime) || 0,
    };
  } catch {
    return null;
  }
}

export function writeSession(session: TcmSession): void {
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
}

export function clearSession(): void {
  if (typeof window === 'undefined') return;
  window.localStorage.removeItem(STORAGE_KEY);
}

export function getToken(): string | null {
  return readSession()?.token ?? null;
}

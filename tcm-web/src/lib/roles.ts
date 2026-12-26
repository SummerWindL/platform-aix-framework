import type { TcmRole } from '../auth/session';

export const ROLE_LABELS: Record<TcmRole, string> = {
  USER: '普通用户',
  CLINICIAN: '临床医师',
  REVIEWER: '质控审阅',
  ADMIN: '管理员',
};

export function roleLabel(role: string | null | undefined): string {
  return role && role in ROLE_LABELS ? ROLE_LABELS[role as TcmRole] : role || '未知角色';
}
export function canViewAllRole(role: string | null | undefined): boolean {
  return role === 'ADMIN' || role === 'CLINICIAN' || role === 'REVIEWER';
}

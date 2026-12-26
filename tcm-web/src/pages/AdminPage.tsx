import { ShieldCheck } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import {
  errorMessage,
  deleteTcmUser,
  listTcmUsers,
  resetTcmUserPassword,
  setTcmUserEnabled,
  updateTcmUserRole,
} from '../api/client';
import type { TcmUserSummary } from '../api/types';
import type { TcmRole } from '../auth/session';
import { useAuth } from '../auth/AuthProvider';
import { ErrorState, InlineAlert, LoadingBlock } from '../components/ui/StateBlock';
import { roleLabel } from '../lib/roles';
import { useDocumentTitle } from '../lib/useDocumentTitle';

const ROLES: TcmRole[] = ['USER', 'CLINICIAN', 'REVIEWER', 'ADMIN'];

export default function AdminPage() {
  useDocumentTitle('角色管理');
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const [message, setMessage] = useState<string | null>(null);
  const [resetFor, setResetFor] = useState<TcmUserSummary | null>(null);
  const [deleteFor, setDeleteFor] = useState<TcmUserSummary | null>(null);
  const [resetPassword, setResetPassword] = useState('');
  const isAdmin = session?.role === 'ADMIN';

  const usersQuery = useQuery({
    queryKey: ['tcm', 'admin', 'users'],
    queryFn: ({ signal }) => listTcmUsers(signal),
    enabled: isAdmin,
  });

  const refresh = async () => {
    await queryClient.invalidateQueries({ queryKey: ['tcm', 'admin', 'users'] });
  };
  const roleMutation = useMutation({
    mutationFn: ({ userId, role }: { userId: string; role: TcmRole }) => updateTcmUserRole(userId, role),
    onSuccess: async (u) => {
      setMessage('已更新 ' + u.displayName + ' 的角色为 ' + roleLabel(u.role));
      await refresh();
    },
  });
  const enabledMutation = useMutation({
    mutationFn: ({ userId, enabled }: { userId: string; enabled: boolean }) => setTcmUserEnabled(userId, enabled),
    onSuccess: async (u) => {
      setMessage((u.displayName) + (u.enabled ? ' 已启用' : ' 已停用，旧 token 已失效'));
      await refresh();
    },
  });
  const resetMutation = useMutation({
    mutationFn: ({ userId, newPassword }: { userId: string; newPassword: string }) =>
      resetTcmUserPassword(userId, newPassword),
    onSuccess: async () => {
      setMessage('密码已重置，旧 token 已失效');
      setResetFor(null);
      setResetPassword('');
      await refresh();
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (userId: string) => deleteTcmUser(userId),
    onSuccess: async () => {
      setMessage('账号已删除，旧 token 已失效');
      setDeleteFor(null);
      await refresh();
    },
  });

  if (!isAdmin) {
    return (
      <div className="page">
        <div className="container"><InlineAlert tone="error">只有管理员可以访问角色管理。</InlineAlert></div>
      </div>
    );
  }

  const users = usersQuery.data ?? [];
  const mutationError = roleMutation.error ?? enabledMutation.error ?? resetMutation.error ?? deleteMutation.error;

  const submitReset = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!resetFor) return;
    resetMutation.mutate({ userId: resetFor.userId, newPassword: resetPassword });
  };

  return (
    <div className="page admin-page">
      <div className="container">
        <p className="eyebrow">ACCESS CONTROL</p>
        <h1>角色管理</h1>
        <p className="admin-page__lead">
          <ShieldCheck size={18} aria-hidden="true" />
          调整 TCM 账号的角色、启用状态与密码。变更会立即撤销对方旧 token，下次登录后生效。
        </p>
        <p className="admin-page__lead">
          角色：普通用户仅看自己的档案；临床医师与质控审阅可只读查看全部档案；管理员可管理账号。
        </p>
        {message ? <InlineAlert tone="info">{message}</InlineAlert> : null}
        {mutationError ? <InlineAlert tone="error">{errorMessage(mutationError)}</InlineAlert> : null}
        {usersQuery.isLoading ? <LoadingBlock label="正在读取用户…" /> : null}
        {usersQuery.isError ? <ErrorState message={errorMessage(usersQuery.error)} /> : null}
        {users.length > 0 ? (
          <div className="admin-users" role="table" aria-label="TCM 用户角色">
            {users.map((user) => {
              const self = user.userId === session?.userId;
              const busy = roleMutation.isPending || enabledMutation.isPending || resetMutation.isPending;
              return (
                <div className="admin-user" role="row" key={user.userId}>
                  <div role="cell">
                    <strong>{user.displayName}</strong>
                    <span className="admin-user__email">{user.email}{user.enabled ? '' : ' · 已停用'}</span>
                  </div>
                  <span className="role-chip">{roleLabel(user.role)}</span>
                  <div className="admin-user__actions">
                    <select
                      aria-label={user.displayName + ' 的角色'}
                      value={user.role}
                      disabled={self || busy}
                      onChange={(event) =>
                        roleMutation.mutate({ userId: user.userId, role: event.target.value as TcmRole })
                      }
                    >
                      {ROLES.map((role) => <option key={role} value={role}>{roleLabel(role)}</option>)}
                    </select>
                    <button
                      type="button"
                      className="btn btn--ghost btn--sm"
                      disabled={self || busy}
                      onClick={() => enabledMutation.mutate({ userId: user.userId, enabled: !user.enabled })}
                    >
                      {user.enabled ? '停用' : '启用'}
                    </button>
                    <button
                      type="button"
                      className="btn btn--ghost btn--sm"
                      disabled={busy}
                      onClick={() => { setResetFor(user); setResetPassword(''); }}
                    >
                      重置密码
                    </button>
                    <button
                      type="button"
                      className="btn btn--ghost btn--sm"
                      disabled={self || busy}
                      onClick={() => setDeleteFor(user)}
                    >
                      删除账号
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        ) : null}
        {resetFor ? (
          <form className="login-form admin-reset-form" onSubmit={submitReset} aria-label="重置用户密码">
            <p>为 <strong>{resetFor.displayName}</strong> 设置新密码（至少 8 位）：</p>
            <div className="field">
              <label className="field__label" htmlFor="admin-reset-password">新密码</label>
              <input
                id="admin-reset-password"
                className="field__input"
                type="password"
                autoComplete="new-password"
                minLength={8}
                value={resetPassword}
                onChange={(event) => setResetPassword(event.target.value)}
                required
              />
            </div>
            <div className="admin-reset-form__buttons">
              <button type="submit" className="btn btn--primary btn--sm" disabled={resetMutation.isPending}>确认重置</button>
              <button type="button" className="btn btn--ghost btn--sm" onClick={() => setResetFor(null)}>取消</button>
            </div>
          </form>
        ) : null}
        {deleteFor ? (
          <div className="admin-reset-form" role="alertdialog" aria-label="确认删除账号">
            <p>确认删除 <strong>{deleteFor.displayName}</strong>（{deleteFor.email}）？旧 token 会立即失效；历史问诊记录保留给管理员。</p>
            <div className="admin-reset-form__buttons">
              <button type="button" className="btn btn--primary btn--sm" disabled={deleteMutation.isPending} onClick={() => deleteMutation.mutate(deleteFor.userId)}>确认删除</button>
              <button type="button" className="btn btn--ghost btn--sm" onClick={() => setDeleteFor(null)}>取消</button>
            </div>
          </div>
        ) : null}
      </div>
    </div>
  );
}

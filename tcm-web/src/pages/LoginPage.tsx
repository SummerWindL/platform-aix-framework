import { ArrowRight, LockKeyhole } from 'lucide-react';
import { useEffect, useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';

import { loginTcm, errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthProvider';
import { InlineAlert } from '../components/ui/StateBlock';
import { useDocumentTitle } from '../lib/useDocumentTitle';

export default function LoginPage() {
  useDocumentTitle('登录 ');
  const { session, signIn } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const from = (location.state as { from?: string } | null)?.from;
  const notice = (location.state as { notice?: string } | null)?.notice;

  useEffect(() => {
    if (session) {
      navigate(from && from.startsWith('/') ? from : '/', { replace: true });
    }
  }, [session, from, navigate]);

  if (session) {
    return null;
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!email.trim() || !password) {
      setError('请输入邮箱和密码');
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      const next = await loginTcm(email.trim(), password);
      signIn(next);
      // 由上面的 effect 根据登录前保存的 from 返回原页面，避免与已登录首页重定向竞争。
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <section className="login-card" aria-labelledby="login-title">
        <p className="eyebrow">岐黄问诊 · TCM ACCESS</p>
        <h1 id="login-title">登录后，再打开这页案卷。</h1>
        <p className="login-card__lead">
          使用 TCM 账号登录。普通用户只能看到自己的问诊档案；管理员可以查看全部档案并管理角色。
        </p>
        {notice ? <InlineAlert tone="success">{notice}</InlineAlert> : null}
        {error ? <InlineAlert tone="error">{error}</InlineAlert> : null}
        <form className="login-form" onSubmit={handleSubmit}>
          <div className="field">
            <label className="field__label" htmlFor="login-email">邮箱</label>
            <input
              id="login-email"
              className="field__input"
              type="email"
              autoComplete="username"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="name@example.com"
              required
            />
          </div>
          <div className="field">
            <label className="field__label" htmlFor="login-password">密码</label>
            <input
              id="login-password"
              className="field__input"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              required
            />
          </div>
          <button type="submit" className="btn btn--primary" disabled={submitting}>
            <LockKeyhole size={16} aria-hidden="true" />
            {submitting ? '正在登录…' : '登录 TCM'}
            <ArrowRight size={16} aria-hidden="true" />
          </button>
        </form>
        <p className="login-card__note">
          还没有账号？<Link to="/register">注册</Link> · 忘记密码请联系管理员重置。
        </p>
      </section>
    </div>
  );
}

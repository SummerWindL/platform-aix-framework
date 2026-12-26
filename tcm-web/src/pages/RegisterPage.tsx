import { ArrowRight } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';

import { errorMessage, registerTcm } from '../api/client';
import { useAuth } from '../auth/AuthProvider';
import { InlineAlert } from '../components/ui/StateBlock';
import { useDocumentTitle } from '../lib/useDocumentTitle';

export default function RegisterPage() {
  useDocumentTitle('注册');
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (password !== confirm) {
      setError('两次密码输入不一致');
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      const next = await registerTcm(email.trim(), displayName.trim(), password);
      signIn(next);
      navigate('/', { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <section className="login-card" aria-labelledby="register-title">
        <p className="eyebrow">岐黄问诊 · TCM ACCESS</p>
        <h1 id="register-title">留一个入口，之后的案卷都归你。</h1>
        <p className="login-card__lead">注册 TCM 普通用户账号。管理员角色只能由管理员在「角色管理」中赋予。</p>
        {error ? <InlineAlert tone="error">{error}</InlineAlert> : null}
        <form className="login-form" onSubmit={handleSubmit}>
          <div className="field">
            <label className="field__label" htmlFor="register-email">邮箱</label>
            <input id="register-email" className="field__input" type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} required />
          </div>
          <div className="field">
            <label className="field__label" htmlFor="register-name">显示名</label>
            <input id="register-name" className="field__input" type="text" autoComplete="name" value={displayName} onChange={(e) => setDisplayName(e.target.value)} placeholder="例如：李医生" />
          </div>
          <div className="field">
            <label className="field__label" htmlFor="register-password">密码（至少 8 位）</label>
            <input id="register-password" className="field__input" type="password" autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} minLength={8} required />
          </div>
          <div className="field">
            <label className="field__label" htmlFor="register-confirm">确认密码</label>
            <input id="register-confirm" className="field__input" type="password" autoComplete="new-password" value={confirm} onChange={(e) => setConfirm(e.target.value)} minLength={8} required />
          </div>
          <button type="submit" className="btn btn--primary" disabled={submitting}>
            {submitting ? '正在注册…' : '注册并登录'}
            <ArrowRight size={16} aria-hidden="true" />
          </button>
        </form>
        <p className="login-card__note">
          已有账号？<Link to="/login">去登录</Link>
        </p>
      </section>
    </div>
  );
}

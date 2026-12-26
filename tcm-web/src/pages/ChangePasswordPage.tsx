import { ArrowLeft } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';

import { changeTcmPassword, errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthProvider';
import { InlineAlert } from '../components/ui/StateBlock';
import { useDocumentTitle } from '../lib/useDocumentTitle';

export default function ChangePasswordPage() {
  useDocumentTitle('修改密码');
  const { signOut } = useAuth();
  const navigate = useNavigate();
  const [oldPassword, setOldPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (newPassword !== confirm) {
      setError('两次新密码输入不一致');
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      await changeTcmPassword(oldPassword, newPassword);
      signOut();
      navigate('/login', { replace: true, state: { notice: '密码已修改，请使用新密码重新登录' } });
    } catch (err) {
      setError(errorMessage(err));
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <section className="login-card" aria-labelledby="change-password-title">
        <p className="eyebrow">ACCOUNT SECURITY</p>
        <h1 id="change-password-title">改个密码，旧令牌一并作废。</h1>
        <p className="login-card__lead">修改成功后，该账号此前签发的所有 TCM token 都会失效，需要用新密码重新登录。</p>
        {error ? <InlineAlert tone="error">{error}</InlineAlert> : null}
        <form className="login-form" onSubmit={handleSubmit}>
          <div className="field">
            <label className="field__label" htmlFor="old-password">原密码</label>
            <input id="old-password" className="field__input" type="password" autoComplete="current-password" value={oldPassword} onChange={(e) => setOldPassword(e.target.value)} required />
          </div>
          <div className="field">
            <label className="field__label" htmlFor="new-password">新密码（至少 8 位）</label>
            <input id="new-password" className="field__input" type="password" autoComplete="new-password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} minLength={8} required />
          </div>
          <div className="field">
            <label className="field__label" htmlFor="confirm-new-password">确认新密码</label>
            <input id="confirm-new-password" className="field__input" type="password" autoComplete="new-password" value={confirm} onChange={(e) => setConfirm(e.target.value)} minLength={8} required />
          </div>
          <button type="submit" className="btn btn--primary" disabled={submitting}>{submitting ? '正在保存…' : '修改密码'}</button>
        </form>
        <p className="login-card__note"><Link to="/"><ArrowLeft size={14} aria-hidden="true" /> 返回首页</Link></p>
      </section>
    </div>
  );
}

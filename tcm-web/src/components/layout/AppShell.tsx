import clsx from 'clsx';
import { ArrowUpRight, Menu, X } from 'lucide-react';
import { useLayoutEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';

import { useAuth } from '../../auth/AuthProvider';
import { roleLabel } from '../../lib/roles';

const NAV_ITEMS = [
  { to: '/', label: '首页', end: true },
  { to: '/consult', label: '问诊台' },
  { to: '/consultations', label: '问诊档案' },
  { to: '/knowledge', label: '知识库' },
  { to: '/guide', label: '指南' },
  { to: '/account/password', label: '修改密码' },
];

function ScrollToTop() {
  const { pathname } = useLocation();
  useLayoutEffect(() => {
    if ('scrollRestoration' in window.history) {
      window.history.scrollRestoration = 'manual';
    }
    const rootStyle = document.documentElement.style;
    const previous = rootStyle.scrollBehavior;
    rootStyle.scrollBehavior = 'auto';
    window.scrollTo(0, 0);
    rootStyle.scrollBehavior = previous;
  }, [pathname]);
  return null;
}

export function AppShell() {
  const [menuOpen, setMenuOpen] = useState(false);
  const { session, signOut } = useAuth();
  const navigate = useNavigate();
  const navItems =
    session?.role === 'ADMIN'
      ? [...NAV_ITEMS, { to: '/admin', label: '角色管理' }]
      : NAV_ITEMS;

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main-content">
        跳到主要内容
      </a>
      <ScrollToTop />

      <header className="site-header">
        <div className="site-header__inner container">
          <Link to="/" className="brand" aria-label="岐黄问诊首页">
            <span className="brand__seal" aria-hidden="true">
              岐
            </span>
            <span className="brand__text">
              <strong>岐黄问诊</strong>
              <small>QIHUANG INQUIRY</small>
            </span>
          </Link>

          <nav
            id="primary-navigation"
            className={clsx('primary-nav', menuOpen && 'primary-nav--open')}
            aria-label="主导航"
            onClick={() => setMenuOpen(false)}
          >
            {navItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) => clsx('primary-nav__link', isActive && 'is-active')}
              >
                {item.label}
              </NavLink>
            ))}
            <Link to="/consult" className="primary-nav__mobile-cta btn btn--primary btn--sm">
              开始问诊
              <ArrowUpRight size={15} aria-hidden="true" />
            </Link>
          </nav>

          <div className="site-header__actions">
            <span className="account-chip" aria-label="当前登录账号">
              <strong>{session?.userName || session?.email}</strong>
              <small>{roleLabel(session?.role)}</small>
            </span>
            <button
              type="button"
              className="btn btn--ghost btn--sm site-header__logout"
              onClick={() => {
                signOut();
                navigate('/login', { replace: true });
              }}
            >
              退出
            </button>
            <Link to="/consult" className="btn btn--primary btn--sm site-header__cta">
              开始问诊
              <ArrowUpRight size={15} aria-hidden="true" />
            </Link>
            <button
              type="button"
              className="site-header__menu"
              aria-label={menuOpen ? '关闭导航菜单' : '打开导航菜单'}
              aria-controls="primary-navigation"
              aria-expanded={menuOpen}
              onClick={() => setMenuOpen((open) => !open)}
            >
              {menuOpen ? <X size={22} aria-hidden="true" /> : <Menu size={22} aria-hidden="true" />}
            </button>
          </div>
        </div>
      </header>

      <main id="main-content" tabIndex={-1}>
        <Outlet />
      </main>

      <footer className="site-footer">
        <div className="site-footer__inner container">
          <div className="site-footer__brand">
            <span className="site-footer__seal" aria-hidden="true">
              岐
            </span>
            <div>
              <p className="site-footer__name">岐黄问诊</p>
              <p className="site-footer__motto">把不适说清楚，让线索回到出处。</p>
            </div>
          </div>
          <p className="site-footer__note">
            本工具仅基于岐黄知识库做症状词命中的规则检索，供中医知识参考，不构成诊断、处方或用药建议。
            请在执业医师指导下使用；急危重症请立即就医。
          </p>
          <div className="site-footer__links">
            <Link to="/consult">问诊台</Link>
            <Link to="/consultations">问诊档案</Link>
            <Link to="/knowledge">知识库</Link>
            <Link to="/guide">使用指南</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}

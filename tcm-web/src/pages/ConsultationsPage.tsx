import clsx from 'clsx';
import { ArrowRight, ChevronLeft, ChevronRight, Plus, Search, X } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';

import { useAuth } from '../auth/AuthProvider';
import { errorMessage } from '../api/client';
import { useConsultations } from '../api/queries';
import type { ConsultationStatus } from '../api/types';
import { InlineAlert, EmptyState, ErrorState, Skeleton } from '../components/ui/StateBlock';
import { StatusBadge } from '../components/ui/StatusBadge';
import { PAGE_SIZE, genderLabel } from '../lib/constants';
import { formatDateTime, formatNumber } from '../lib/format';
import { useDocumentTitle } from '../lib/useDocumentTitle';
import { canViewAllRole } from '../lib/roles';

const STATUS_OPTIONS: Array<{ value: ConsultationStatus | undefined; label: string }> = [
  { value: undefined, label: '全部' },
  { value: 'ANALYZED', label: '已分析' },
  { value: 'COMPLETED', label: '已归档' },
];

export default function ConsultationsPage() {
  useDocumentTitle('问诊档案');
  const [searchParams, setSearchParams] = useSearchParams();
  const location = useLocation();
  const { session } = useAuth();
  const mayViewAll = canViewAllRole(session?.role);
  const showAll = mayViewAll && searchParams.get('all') === '1';

  const rawStatus = searchParams.get('status');
  const status: ConsultationStatus | undefined =
    rawStatus === 'ANALYZED' || rawStatus === 'COMPLETED' ? rawStatus : undefined;
  const keyword = (searchParams.get('keyword') ?? '').trim();
  const parsedPage = Number.parseInt(searchParams.get('page') ?? '1', 10);
  const pageNum = Number.isFinite(parsedPage) && parsedPage > 0 ? parsedPage : 1;

  const [keywordInput, setKeywordInput] = useState(keyword);
  const [syncedKeyword, setSyncedKeyword] = useState(keyword);
  if (keyword !== syncedKeyword) {
    setSyncedKeyword(keyword);
    setKeywordInput(keyword);
  }

  const query = useConsultations({
    status,
    keyword: keyword || undefined,
    pageNum,
    pageSize: PAGE_SIZE,
    all: showAll || undefined,
  });

  const items = query.data?.items ?? [];
  const total = query.data?.total ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / PAGE_SIZE));
  const notice = (location.state as { notice?: string } | null)?.notice;
  const hasFilter = Boolean(status || keyword || showAll);

  const updateParams = (mutator: (params: URLSearchParams) => void) => {
    const next = new URLSearchParams(searchParams);
    mutator(next);
    setSearchParams(next, { replace: true });
  };

  const selectStatus = (value: ConsultationStatus | undefined) => {
    updateParams((params) => {
      if (value) params.set('status', value);
      else params.delete('status');
      params.set('page', '1');
    });
  };

  const submitSearch = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    updateParams((params) => {
      const value = keywordInput.trim();
      if (value) params.set('keyword', value);
      else params.delete('keyword');
      params.set('page', '1');
    });
  };

  const clearFilters = () => {
    const next = new URLSearchParams();
    setSearchParams(next, { replace: true });
  };

  const goToPage = (value: number) => {
    updateParams((params) => {
      if (value <= 1) params.delete('page');
      else params.set('page', String(value));
    });
  };

  return (
    <div className="page archive-page">
      <div className="container">
        <nav className="crumbs" aria-label="面包屑">
          <Link to="/">首页</Link>
          <span aria-hidden="true">/</span>
          <span>问诊档案</span>
        </nav>

        <header className="page-head archive-head">
          <div>
            <p className="eyebrow">问诊档案 · ARCHIVE</p>
            <h1>案卷叠起来，<br />就有迹可循。</h1>
            <p className="page-head__lead">每一次问诊留下的线索、参考和回响。后来补上的四诊，也会成为这条路上的一笔。</p>
          </div>
          <Link to="/consult" className="btn btn--primary btn--lg">
            <Plus size={18} aria-hidden="true" />
            新的问诊
          </Link>
        </header>

        {notice ? (
          <InlineAlert tone="success" role="status">
            {notice}
          </InlineAlert>
        ) : null}

        <div className="archive-toolbar">
          <div className="archive-status" role="group" aria-label="按状态筛选">
            {STATUS_OPTIONS.map((option) => (
              <button
                key={option.label}
                type="button"
                className={clsx('filter-pill', status === option.value && 'is-active')}
                aria-pressed={status === option.value}
                onClick={() => selectStatus(option.value)}
              >
                {option.label}
              </button>
            ))}
          </div>

          <form className="archive-search" role="search" onSubmit={submitSearch}>
            <label className="sr-only" htmlFor="archive-keyword">
              搜索患者姓名或主诉
            </label>
            <Search size={17} aria-hidden="true" />
            <input
              id="archive-keyword"
              type="search"
              value={keywordInput}
              onChange={(event) => setKeywordInput(event.target.value)}
              placeholder="搜索姓名或主诉"
            />
            {keywordInput ? (
              <button
                type="button"
                className="archive-search__clear"
                aria-label="清空搜索词"
                onClick={() => {
                  setKeywordInput('');
                  updateParams((params) => {
                    params.delete('keyword');
                    params.set('page', '1');
                  });
                }}
              >
                <X size={15} aria-hidden="true" />
              </button>
            ) : null}
            <button type="submit" className="btn btn--ghost btn--sm">
              搜索
            </button>
          </form>
        </div>

        <div className="archive-summary">
          <p aria-live="polite">
            {query.isPending ? '正在整理案卷…' : '共 ' + formatNumber(total) + ' 份案卷'}
          </p>
          {mayViewAll ? (
            <label className="archive-admin-toggle">
              <input
                type="checkbox"
                checked={showAll}
                onChange={(event) => {
                  updateParams((params) => {
                    if (event.target.checked) params.set('all', '1');
                    else params.delete('all');
                    params.set('page', '1');
                  });
                }}
              />
              查看全部用户的问诊
            </label>
          ) : null}
          {hasFilter ? (
            <button type="button" className="text-link" onClick={clearFilters}>
              清除筛选
            </button>
          ) : null}
        </div>

        {query.isPending ? (
          <div className="archive-list" aria-busy="true">
            {[0, 1, 2, 3].map((item) => (
              <div className="archive-row archive-row--skeleton" key={item}>
                <Skeleton className="skeleton--short" />
                <Skeleton className="skeleton--line" />
                <Skeleton className="skeleton--short" />
              </div>
            ))}
          </div>
        ) : query.isError ? (
          <ErrorState message={errorMessage(query.error)} onRetry={() => query.refetch()} />
        ) : items.length === 0 ? (
          <EmptyState
            eyebrow={hasFilter ? 'NO MATCH' : 'A FRESH PAGE'}
            title={hasFilter ? '这一组筛选下，还没有案卷。' : '还没有问诊记录。'}
            description={
              hasFilter
                ? '换一个关键词，或者放宽状态筛选。'
                : '写下第一句主诉，让不适有一个被整理的位置。'
            }
          >
            {hasFilter ? (
              <button type="button" className="btn btn--ghost" onClick={clearFilters}>
                清除筛选
              </button>
            ) : (
              <Link to="/consult" className="btn btn--primary">
                开始第一次问诊
                <ArrowRight size={17} aria-hidden="true" />
              </Link>
            )}
          </EmptyState>
        ) : (
          <ul className="archive-list">
            {items.map((item) => (
              <li key={item.id}>
                <Link to={'/consultations/' + item.id} className="archive-row">
                  <span className="archive-row__id">
                    <span>案卷</span>
                    <strong>#{String(item.id).padStart(4, '0')}</strong>
                  </span>
                  <span className="archive-row__main">
                    <span className="archive-row__complaint">{item.chiefComplaint}</span>
                    <span className="archive-row__meta">
                      {item.patientName || '未署名'}
                      <i aria-hidden="true">·</i>
                      {genderLabel(item.gender)}
                      {item.age !== null && item.age !== undefined ? (
                        <>
                          <i aria-hidden="true">·</i>
                          {item.age} 岁
                        </>
                      ) : null}
                      <i aria-hidden="true">·</i>
                      {formatDateTime(item.createdAt)}
                    </span>
                  </span>
                  <span className="archive-row__status">
                    <StatusBadge status={item.status} />
                  </span>
                  <span className="archive-row__count">
                    {item.recommendationCount ?? 0}
                    <small> 条参考</small>
                  </span>
                  <span className="archive-row__arrow" aria-hidden="true">
                    <ArrowRight size={18} />
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        )}

        {!query.isPending && !query.isError && total > 0 ? (
          <nav className="pagination" aria-label="问诊档案分页">
            <button
              type="button"
              className="pagination__btn"
              disabled={pageNum <= 1}
              onClick={() => goToPage(pageNum - 1)}
              aria-label="上一页"
            >
              <ChevronLeft size={17} aria-hidden="true" />
              上一页
            </button>
            <span className="pagination__now">
              第 <strong>{pageNum}</strong> / {totalPages} 页
            </span>
            <button
              type="button"
              className="pagination__btn"
              disabled={pageNum >= totalPages}
              onClick={() => goToPage(pageNum + 1)}
              aria-label="下一页"
            >
              下一页
              <ChevronRight size={17} aria-hidden="true" />
            </button>
          </nav>
        ) : null}
      </div>
    </div>
  );
}

import clsx from 'clsx';
import { ChevronLeft, ChevronRight, Search, X } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';

import { errorMessage } from '../api/client';
import { useCategories, useKnowledgeSearch, useStats } from '../api/queries';
import type { KnowledgeSource, TcmCategoryNode } from '../api/types';
import CategoryProfile from '../components/knowledge/CategoryProfile';
import { CategoryTree } from '../components/knowledge/CategoryTree';
import { KnowledgeCard } from '../components/knowledge/KnowledgeCard';
import {
  EmptyState,
  ErrorState,
  LoadingBlock,
  SkeletonCard,
} from '../components/ui/StateBlock';
import {
  KNOWLEDGE_PAGE_SIZE,
  SOURCE_META,
  SOURCE_ORDER,
  isKnowledgeSource,
  sourceCount,
} from '../lib/constants';
import { formatNumber } from '../lib/format';
import { useDocumentTitle } from '../lib/useDocumentTitle';

function findCategoryNode(nodes: TcmCategoryNode[], id: number): TcmCategoryNode | null {
  for (const node of nodes) {
    if (node.id === id) return node;
    if (node.children) {
      const found = findCategoryNode(node.children, id);
      if (found) return found;
    }
  }
  return null;
}

export default function KnowledgePage() {
  useDocumentTitle('知识库');
  const [searchParams, setSearchParams] = useSearchParams();
  const rawSource = searchParams.get('source');
  const source: KnowledgeSource = isKnowledgeSource(rawSource) ? rawSource : 'formula';
  const keyword = (searchParams.get('keyword') ?? '').trim();
  const categoryRaw = searchParams.get('categoryId');
  let categoryId: number | null = null;
  if (categoryRaw !== null && /^[0-9]+$/.test(categoryRaw)) {
    const candidate = Number(categoryRaw);
    if (Number.isSafeInteger(candidate)) categoryId = candidate;
  }
  const pageCandidate = Number.parseInt(searchParams.get('page') ?? '1', 10);
  const pageNum = Number.isFinite(pageCandidate) && pageCandidate > 0 ? pageCandidate : 1;

  const [keywordInput, setKeywordInput] = useState(keyword);
  const [syncedKeyword, setSyncedKeyword] = useState(keyword);
  if (keyword !== syncedKeyword) {
    setSyncedKeyword(keyword);
    setKeywordInput(keyword);
  }

  const statsQuery = useStats();
  const categoriesQuery = useCategories();
  const searchQuery = useKnowledgeSearch({
    source,
    keyword: keyword || undefined,
    categoryId,
    pageNum,
    pageSize: KNOWLEDGE_PAGE_SIZE,
  });

  const stats = statsQuery.data;
  const items = searchQuery.data?.items ?? [];
  const total = searchQuery.data?.total ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / KNOWLEDGE_PAGE_SIZE));
  const categories = categoriesQuery.data ?? [];
  const selectedCategory = categoryId === null ? null : findCategoryNode(categories, categoryId);
  const categoryTitle =
    categoryId === null ? null : selectedCategory?.title ?? '分类 #' + categoryId;
  const categoryDirectEmpty =
    categoryId !== null && selectedCategory?.contentCount === 0 && !selectedCategory?.hasProfile;
  const categoryProfileOnly =
    categoryId !== null && Boolean(selectedCategory?.hasProfile) && total === 0 && !keyword;
  const hasFilter = Boolean(keyword || categoryId !== null);

  const updateParams = (mutator: (params: URLSearchParams) => void) => {
    const next = new URLSearchParams(searchParams);
    mutator(next);
    setSearchParams(next, { replace: true });
  };

  const scrollToResults = () => {
    window.setTimeout(() => {
      document.getElementById('knowledge-results')?.scrollIntoView({ block: 'start' });
    }, 0);
  };

  const selectSource = (nextSource: KnowledgeSource) => {
    updateParams((params) => {
      params.set('source', nextSource);
      params.delete('categoryId');
      params.set('page', '1');
    });
  };

  const selectCategory = (node: TcmCategoryNode) => {
    if (node.id === null) return;
    updateParams((params) => {
      params.set('categoryId', String(node.id));
      params.set('page', '1');
      // 目录节点经常只属于一个来源（例如中医书籍→典籍理论、中药材→herb）。
      // 当前 source 直接命中数为 0 时，切到直接命中最多、实际有内容的 source，避免出现误导性的空结果。
      const currentCount = node.contentCounts?.[source] ?? 0;
      if (currentCount === 0 && node.preferredSource) {
        params.set('source', node.preferredSource);
      }
    });
    scrollToResults();
  };

  const searchCategoryByName = () => {
    const value = selectedCategory?.title ?? categoryTitle;
    if (!value || value.startsWith('分类 #')) return;
    setKeywordInput(value);
    updateParams((params) => {
      params.delete('categoryId');
      params.set('keyword', value);
      params.set('source', 'article');
      params.set('page', '1');
    });
    scrollToResults();
  };

  const clearCategory = () => {
    updateParams((params) => {
      params.delete('categoryId');
      params.set('page', '1');
    });
  };

  const clearFilters = () => {
    updateParams((params) => {
      params.delete('keyword');
      params.delete('categoryId');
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
    scrollToResults();
  };

  const goToPage = (value: number) => {
    updateParams((params) => {
      if (value <= 1) params.delete('page');
      else params.set('page', String(value));
    });
    scrollToResults();
  };

  return (
    <div className="page knowledge-page">
      <div className="container">
        <nav className="crumbs" aria-label="面包屑">
          <Link to="/">首页</Link>
          <span aria-hidden="true">/</span>
          <span>知识库</span>
        </nav>

        <header className="page-head knowledge-head">
          <div>
            <p className="eyebrow">KNOWLEDGE · HERITAGE</p>
            <h1>循着线索，<br />去看原文。</h1>
            <p className="page-head__lead">
              从岐黄的四类知识里按图索骥。点开任意一条，能看到原表字段、正文和它的同分类线索。
            </p>
          </div>
          <div className="knowledge-head__total" aria-label="知识总量">
            <strong>{formatNumber(stats?.knowledgeTotal)}</strong>
            <span>条知识 · 4 个来源</span>
            <small>
              还有 {formatNumber(stats?.categoryCount)} 个分类索引 · {formatNumber(stats?.profileCount)} 份分类档案
            </small>
          </div>
        </header>

        <div className="knowledge-tabs" role="group" aria-label="按知识源筛选">
          {SOURCE_ORDER.map((item) => (
            <button
              key={item}
              type="button"
              className={clsx('knowledge-tab', source === item && 'is-active')}
              data-source={item}
              aria-pressed={source === item}
              onClick={() => selectSource(item)}
            >
              <span className="knowledge-tab__seal" aria-hidden="true">
                {SOURCE_META[item].seal}
              </span>
              <span className="knowledge-tab__name">{SOURCE_META[item].label}</span>
              <span className="knowledge-tab__count">
                {stats ? formatNumber(sourceCount(stats, item)) : '—'}
              </span>
            </button>
          ))}
        </div>

        <form className="knowledge-search" role="search" onSubmit={submitSearch}>
          <Search size={20} aria-hidden="true" />
          <label className="sr-only" htmlFor="knowledge-keyword">
            搜索岐黄知识
          </label>
          <input
            id="knowledge-keyword"
            type="search"
            value={keywordInput}
            onChange={(event) => setKeywordInput(event.target.value)}
            placeholder={'在 ' + SOURCE_META[source].label + ' 中搜索症状、药名、书名…'}
            maxLength={100}
          />
          {keywordInput ? (
            <button
              type="button"
              className="knowledge-search__clear"
              aria-label="清空搜索词"
              onClick={() => {
                setKeywordInput('');
                updateParams((params) => {
                  params.delete('keyword');
                  params.set('page', '1');
                });
              }}
            >
              <X size={16} aria-hidden="true" />
            </button>
          ) : null}
          <button type="submit" className="btn btn--primary">
            检索
          </button>
        </form>

        <div className="knowledge-layout">
          <div className="knowledge-layout__side">
            {categoriesQuery.isPending ? (
              <div className="category-loading">
                <LoadingBlock label="正在整理分类索引…" />
              </div>
            ) : categoriesQuery.isError ? (
              <ErrorState
                message={errorMessage(categoriesQuery.error)}
                onRetry={() => categoriesQuery.refetch()}
              />
            ) : (
              <CategoryTree
                categories={categories}
                selectedId={categoryId}
                onSelect={selectCategory}
                onClear={clearCategory}
              />
            )}
          </div>

          <section className="knowledge-results" id="knowledge-results" aria-label="知识检索结果">
            <div className="knowledge-results__head">
              <div>
                <p className="eyebrow">INDEX · {SOURCE_META[source].latin}</p>
                <h2>
                  {keyword
                    ? '“' + keyword + '”的检索'
                    : selectedCategory?.hasProfile
                      ? '「' + categoryTitle + '」的关联条目'
                      : '浏览 ' + SOURCE_META[source].label}
                </h2>
                {categoryTitle ? (
                  <button type="button" className="active-filter" onClick={clearCategory}>
                    分类：{categoryTitle}
                    <X size={13} aria-hidden="true" />
                  </button>
                ) : null}
              </div>
              <p className="knowledge-results__count" aria-live="polite">
                {searchQuery.isPending ? '正在检索…' : '共 ' + formatNumber(total) + ' 条'}
              </p>
            </div>

            {categoryId !== null && selectedCategory?.hasProfile ? (
              <CategoryProfile categoryId={categoryId} />
            ) : null}

            {searchQuery.isPending ? (
              <div className="knowledge-grid" aria-busy="true">
                {[0, 1, 2, 3].map((item) => (
                  <SkeletonCard key={item} />
                ))}
              </div>
            ) : searchQuery.isError ? (
              <ErrorState message={errorMessage(searchQuery.error)} onRetry={() => searchQuery.refetch()} />
            ) : items.length === 0 ? (
              <EmptyState
                eyebrow={
                  categoryDirectEmpty ? 'DIRECTORY ONLY' : categoryProfileOnly ? 'ARCHIVE ONLY' : 'NO MATCH'
                }
                title={
                  categoryDirectEmpty
                    ? '「' + categoryTitle + '」暂未收录可检索的内容。'
                    : categoryProfileOnly
                      ? '这个分类没有额外的同分类条目。'
                      : '这一页，还是空的。'
                }
                description={
                  categoryDirectEmpty
                    ? '这个分类目录没有可以直接检索的内容。这是源数据的目录空项，不是检索失败。可以改用关键词全文搜索。'
                    : categoryProfileOnly
                      ? '分类档案已在上方展示；你仍然可以回到分类树，或使用关键词继续检索其他内容。'
                      : '换一个词，或者放宽分类范围。有些线索需要再走两步才遇得到。'
                }
              >
                {categoryProfileOnly ? (
                  <button type="button" className="btn btn--ghost" onClick={clearCategory}>
                    浏览其他分类
                  </button>
                ) : categoryDirectEmpty ? (
                  <>
                    <button type="button" className="btn btn--ghost" onClick={searchCategoryByName}>
                      在综合知识里搜「{categoryTitle}」
                    </button>
                    <button type="button" className="btn btn--ghost" onClick={clearCategory}>
                      换一个分类
                    </button>
                  </>
                ) : hasFilter ? (
                  <button type="button" className="btn btn--ghost" onClick={clearFilters}>
                    清除筛选
                  </button>
                ) : null}
                <Link to="/consult" className="btn btn--text">
                  或从一句主诉开始问诊
                </Link>
              </EmptyState>
            ) : (
              <div className={clsx('knowledge-grid', searchQuery.isFetching && 'is-fetching')} aria-busy={searchQuery.isFetching}>
                {items.map((item) => (
                  <KnowledgeCard key={item.source + '-' + item.id} item={item} />
                ))}
              </div>
            )}

            {!searchQuery.isPending && !searchQuery.isError && total > 0 ? (
              <nav className="pagination" aria-label="知识列表分页">
                <button
                  type="button"
                  className="pagination__btn"
                  disabled={pageNum <= 1}
                  onClick={() => goToPage(pageNum - 1)}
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
                >
                  下一页
                  <ChevronRight size={17} aria-hidden="true" />
                </button>
              </nav>
            ) : null}
          </section>
        </div>
      </div>
    </div>
  );
}

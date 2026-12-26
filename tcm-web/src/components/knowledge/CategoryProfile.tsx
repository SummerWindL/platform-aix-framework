import { BookOpen } from 'lucide-react';
import { useMemo } from 'react';

import { errorMessage } from '../../api/client';
import { useCategoryDetail } from '../../api/queries';
import { formatNumber, normalizeSourceText } from '../../lib/format';
import { ErrorState, LoadingBlock } from '../ui/StateBlock';

function toParagraphs(raw: string | null | undefined): string[] {
  return normalizeSourceText(raw)
    .split(/\n+/)
    .map((part) => part.trim())
    .filter(Boolean);
}

/**
 * 分类自身带的可读档案（分类目录 cell_jianjie / cell_neirong）。
 * 典型例子是“名医 → 沈丕安”：它没有 typeid 命中的知识行，却是一篇完整的人物档案。
 * 文本只经 normalizeSourceText 后交给 React 文本节点，不使用 innerHTML。
 */
export default function CategoryProfile({ categoryId }: { categoryId: number }) {
  const query = useCategoryDetail(categoryId);
  const detail = query.data;
  const summaryParagraphs = useMemo(() => toParagraphs(detail?.summary), [detail?.summary]);
  const contentParagraphs = useMemo(() => toParagraphs(detail?.content), [detail?.content]);

  if (query.isPending) {
    return (
      <div className="category-profile category-profile--loading" aria-busy="true">
        <LoadingBlock label="正在翻阅这份分类档案…" />
      </div>
    );
  }
  if (query.isError) {
    return <ErrorState message={errorMessage(query.error)} onRetry={() => query.refetch()} />;
  }
  if (!detail || !detail.hasProfile) {
    return null;
  }

  const lead = contentParagraphs[0] ?? null;
  const rest = contentParagraphs.slice(1);
  const path = [detail.channelTitle, detail.sectionTitle].filter(Boolean).join(' / ');

  return (
    <article className="category-profile" aria-label={detail.title + ' 分类档案'}>
      <header className="category-profile__head">
        <div>
          <p className="eyebrow">ARCHIVE · {detail.channelTitle ?? '知识档案'}</p>
          <h2 className="category-profile__title">{detail.title}</h2>
          <p className="category-profile__meta">
            {path}
            {detail.contentLength > 0 ? ' · ' + formatNumber(detail.contentLength) + ' 字' : ''}
          </p>
        </div>
        <BookOpen size={30} aria-hidden="true" />
      </header>

      {summaryParagraphs.length > 0 ? (
        <div className="category-profile__summary">
          {summaryParagraphs.map((paragraph, index) => (
            <p key={index}>{paragraph}</p>
          ))}
        </div>
      ) : null}

      {lead ? <p className="category-profile__lead">{lead}</p> : null}

      {rest.length > 0 ? (
        <details className="category-profile__more">
          <summary>继续阅读此档案</summary>
          <div className="category-profile__body">
            {rest.map((paragraph, index) => (
              <p key={index}>{paragraph}</p>
            ))}
          </div>
        </details>
      ) : null}
    </article>
  );
}

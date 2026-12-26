import { ArrowLeft, ArrowRight } from 'lucide-react';
import { useMemo } from 'react';
import { Link, useParams } from 'react-router-dom';

import { ApiError, errorMessage } from '../api/client';
import { useKnowledgeDetail, useRelated, useSameName } from '../api/queries';
import type { KnowledgeSource } from '../api/types';
import { KnowledgeCard } from '../components/knowledge/KnowledgeCard';
import { SourceBadge } from '../components/ui/SourceBadge';
import { ErrorState, LoadingBlock } from '../components/ui/StateBlock';
import { SOURCE_META, isKnowledgeSource } from '../lib/constants';
import { attributeText, normalizeSourceText, splitParagraphs } from '../lib/format';
import { FORMULA_PRIMARY_FIELDS, HERB_PRIMARY_FIELDS, fieldLabel } from '../lib/labels';
import { useDocumentTitle } from '../lib/useDocumentTitle';
import NotFoundPage from './NotFoundPage';

function textOf(attributes: Record<string, unknown>, key: string): string {
  const value = attributes[key];
  if (value === null || value === undefined) {
    return '';
  }
  return String(value);
}

export default function KnowledgeDetailPage() {
  const params = useParams();
  const rawSource = params.source ?? '';
  const source: KnowledgeSource | null = isKnowledgeSource(rawSource) ? rawSource : null;
  const numericId = Number(params.id);
  const validId = Number.isInteger(numericId) && numericId > 0;
  const querySource = source ?? 'formula';
  const queryId = validId ? numericId : Number.NaN;
  const detailQuery = useKnowledgeDetail(querySource, queryId);
  const relatedQuery = useRelated(querySource, queryId, 4);
  const sameNameQuery = useSameName(querySource, queryId, 4);
  useDocumentTitle(detailQuery.data?.title ?? '知识详情');

  const attributeEntries = useMemo(
    () => Object.entries(detailQuery.data?.attributes ?? {}),
    [detailQuery.data],
  );

  if (!source || !validId) {
    return (
      <NotFoundPage
        title="没有这条知识条目。"
        description="source 只能是 formula、herb、theory 或 article，条目编号应为正整数。"
      />
    );
  }

  if (detailQuery.isPending) {
    return (
      <div className="page knowledge-detail-page">
        <div className="container">
          <div className="case-loading">
            <LoadingBlock label="正在翻开这条原文…" />
          </div>
        </div>
      </div>
    );
  }

  if (detailQuery.isError) {
    if (detailQuery.error instanceof ApiError && detailQuery.error.code === 404) {
      return (
        <NotFoundPage
          title="没有这条知识条目。"
          description="它可能不属于当前的 source，或者已经从岐黄知识库中移除。"
        />
      );
    }
    return (
      <div className="page knowledge-detail-page">
        <div className="container case-loading">
          <ErrorState message={errorMessage(detailQuery.error)} onRetry={() => detailQuery.refetch()} />
          <Link to="/knowledge" className="text-link">
            <ArrowLeft size={15} aria-hidden="true" />
            回到知识库
          </Link>
        </div>
      </div>
    );
  }

  const detail = detailQuery.data;
  const attributes = detail.attributes ?? {};
  const title = detail.title || textOf(attributes, 'mingcheng') || textOf(attributes, 'biaoti') || '未命名条目';
  const primaryKeys =
    source === 'formula' ? FORMULA_PRIMARY_FIELDS : source === 'herb' ? HERB_PRIMARY_FIELDS : [];
  const primaryBlocks = primaryKeys
    .map((key) => ({
      key,
      label: fieldLabel(key),
      value: normalizeSourceText(textOf(attributes, key)),
    }))
    .filter((block) => block.value.length > 0);

  const content = normalizeSourceText(textOf(attributes, 'neirong'));
  const paragraphs = splitParagraphs(content);
  const notes = source === 'article' ? textOf(attributes, 'zhailu') : '';
  const keyword = source === 'article' ? textOf(attributes, 'keyword') : '';
  const isNarrative = source === 'theory' || source === 'article';
  const rawEntries = attributeEntries.filter(
    ([key, value]) =>
      value !== null &&
      value !== undefined &&
      value !== '' &&
      !primaryKeys.includes(key) &&
      !['neirong', 'mingcheng', 'biaoti'].includes(key),
  );
  const subtitle =
    source === 'formula' || source === 'herb'
      ? textOf(attributes, 'pinyin')
      : source === 'article'
        ? keyword || notes
        : '';
  const related = relatedQuery.data ?? [];
  const sameNames = sameNameQuery.data ?? [];

  return (
    <div className="page knowledge-detail-page" data-source={source}>
      <div className="container">
        <nav className="crumbs" aria-label="面包屑">
          <Link to="/">首页</Link>
          <span aria-hidden="true">/</span>
          <Link to={'/knowledge?source=' + source}>知识库</Link>
          <span aria-hidden="true">/</span>
          <span>{SOURCE_META[source].label}</span>
        </nav>

        <header className="knowledge-detail-head">
          <div className="knowledge-detail-head__badge">
            <SourceBadge source={source} withSeal />
            {detail.categoryName ? <span className="knowledge-detail-head__category">{detail.categoryName}</span> : null}
          </div>
          <h1>{title}</h1>
          {subtitle ? <p className="knowledge-detail-head__subtitle">{subtitle}</p> : null}
          <div className="knowledge-detail-head__meta">
            <span>条目 #{detail.id}</span>
            <i aria-hidden="true">·</i>
            <span>typeid {detail.categoryId ?? '—'}</span>
            {source === 'article' && textOf(attributes, 'shijian') ? (
              <>
                <i aria-hidden="true">·</i>
                <span>{textOf(attributes, 'shijian').slice(0, 10)}</span>
              </>
            ) : null}
            {source === 'formula' || source === 'herb' ? (
              <>
                <i aria-hidden="true">·</i>
                <span>{textOf(attributes, 'chuchu') || '出处未注明'}</span>
              </>
            ) : null}
          </div>
        </header>

        <div className="knowledge-detail-layout">
          <article className="knowledge-article">
            {isNarrative ? (
              <>
                {paragraphs.length > 0 ? (
                  <div className="prose">
                    {paragraphs.map((paragraph, index) => (
                      <p key={index}>{paragraph}</p>
                    ))}
                  </div>
                ) : (
                  <p className="knowledge-detail-empty">这条条目没有可展示的正文。</p>
                )}
              </>
            ) : (
              <div className="detail-blocks">
                {primaryBlocks.map((block, index) => (
                  <section key={block.key} className={index === 0 ? 'detail-block detail-block--lead' : 'detail-block'}>
                    <h2>{block.label}</h2>
                    <p>{block.value}</p>
                  </section>
                ))}
                {primaryBlocks.length === 0 ? (
                  <p className="knowledge-detail-empty">这条条目没有可展示的摘要内容。</p>
                ) : null}
              </div>
            )}

            <details className="raw-fields">
              <summary>
                查看原表字段
                <span>{rawEntries.length}</span>
              </summary>
              <dl>
                {rawEntries.map(([key, value]) => (
                  <div key={key}>
                    <dt>{fieldLabel(key)}</dt>
                    <dd>{attributeText(value)}</dd>
                  </div>
                ))}
              </dl>
            </details>

            <div className="knowledge-article__foot">
              <Link to={'/knowledge?source=' + source} className="text-link">
                <ArrowLeft size={15} aria-hidden="true" />
                回到{SOURCE_META[source].label}知识库
              </Link>
            </div>
          </article>

          <aside className="knowledge-detail-side">
            <div className="side-card">
              <p className="eyebrow">SOURCE NOTE</p>
              <h2>关于这条原文</h2>
              <dl className="case-facts">
                <div>
                  <dt>知识源</dt>
                  <dd>{SOURCE_META[source].label}</dd>
                </div>
                <div>
                  <dt>分类</dt>
                  <dd>{detail.categoryName ?? '未分类'}</dd>
                </div>
                <div>
                  <dt>typeid</dt>
                  <dd>{detail.categoryId ?? '—'}</dd>
                </div>
              </dl>
              <p className="knowledge-detail-side__note">
                原文内容来自已整理的中医典籍资料，可能含旧网站格式与时代局限。请带着审慎阅读，不要把原文直接当作个人用药建议。
              </p>
              <Link to="/consult" className="btn btn--primary btn--block">
                带着问题去问诊
                <ArrowRight size={17} aria-hidden="true" />
              </Link>
            </div>
          </aside>
        </div>

        {sameNames.length > 0 ? (
          <section className="related-section related-section--same-name" aria-labelledby="same-name-heading">
            <div className="case-block__head">
              <div>
                <p className="eyebrow">SAME NAME · ALTERNATE SOURCES</p>
                <h2 id="same-name-heading">同名条目，另有这些出处。</h2>
                <p className="related-section__note">
                  同名不等于同方：不同出处的药味与主治可能不同，请逐条对读。
                </p>
              </div>
              <span className="case-block__count">{sameNames.length} 条</span>
            </div>
            <div className="knowledge-grid">
              {sameNames.map((item) => (
                <KnowledgeCard key={'same-' + item.source + '-' + item.id} item={item} />
              ))}
            </div>
          </section>
        ) : null}

        <section className="related-section" aria-labelledby="related-heading">
          <div className="case-block__head">
            <div>
              <p className="eyebrow">NEARBY PAGES</p>
              <h2 id="related-heading">同分类里，还有这些。</h2>
            </div>
            <span className="case-block__count">{related.length} 条</span>
          </div>
          {relatedQuery.isPending ? (
            <LoadingBlock label="正在找相邻的条目…" />
          ) : relatedQuery.isError ? (
            <ErrorState message={errorMessage(relatedQuery.error)} onRetry={() => relatedQuery.refetch()} />
          ) : related.length > 0 ? (
            <div className="knowledge-grid">
              {related.map((item) => (
                <KnowledgeCard key={item.source + '-' + item.id} item={item} />
              ))}
            </div>
          ) : (
            <p className="knowledge-detail-empty">这个分类里暂时没有别的相关条目。</p>
          )}
        </section>
      </div>
    </div>
  );
}

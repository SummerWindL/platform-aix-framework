import { ArrowLeft, Check, LoaderCircle, PencilLine, RotateCcw, Trash2 } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';

import { ApiError, errorMessage } from '../api/client';
import {
  useCompleteConsultation,
  useConsultation,
  useDeleteConsultation,
  useReanalyzeConsultation,
} from '../api/queries';
import type { KnowledgeSource, TcmRecommendation } from '../api/types';
import { IntakeSheet } from '../components/consultation/IntakeSheet';
import { RecommendationCard } from '../components/consultation/RecommendationCard';
import {
  EmptyState,
  ErrorState,
  InlineAlert,
  LoadingBlock,
} from '../components/ui/StateBlock';
import { StatusBadge } from '../components/ui/StatusBadge';
import { UrgentBanner } from '../components/ui/UrgentBanner';
import { SOURCE_META, SOURCE_ORDER, genderLabel } from '../lib/constants';
import { formatDateTime } from '../lib/format';
import { useDocumentTitle } from '../lib/useDocumentTitle';
import NotFoundPage from './NotFoundPage';

const FALLBACK_DISCLAIMER =
  '本结果仅基于 岐黄知识库的症状词命中做规则检索，供中医知识学习参考，不构成诊断、处方或用药建议。';

export default function ConsultationDetailPage() {
  useDocumentTitle('问诊详情');
  const params = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const numericId = Number(params.id);
  const validId = Number.isInteger(numericId) && numericId > 0;

  const query = useConsultation(validId ? numericId : Number.NaN);
  const completeMutation = useCompleteConsultation(validId ? numericId : Number.NaN);
  const reanalyzeMutation = useReanalyzeConsultation(validId ? numericId : Number.NaN);
  const deleteMutation = useDeleteConsultation();

  const [tab, setTab] = useState<KnowledgeSource>('formula');
  const [editing, setEditing] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);

  const created = Boolean((location.state as { created?: boolean } | null)?.created);

  const grouped = useMemo(() => {
    const map: Record<KnowledgeSource, TcmRecommendation[]> = {
      formula: [],
      herb: [],
      theory: [],
      article: [],
    };
    query.data?.analysis?.recommendations.forEach((recommendation) => {
      map[recommendation.source].push(recommendation);
    });
    return map;
  }, [query.data]);

  if (!validId) {
    return (
      <NotFoundPage
        title="没有这张案卷。"
        description="案卷编号应该是一个正整数。回到问诊档案再选一份吧。"
      />
    );
  }

  if (query.isPending) {
    return (
      <div className="page detail-page">
        <div className="container">
          <div className="case-loading">
            <LoadingBlock label="正在翻开这份案卷…" />
          </div>
        </div>
      </div>
    );
  }

  if (query.isError) {
    if (query.error instanceof ApiError && query.error.code === 404) {
      return (
        <NotFoundPage
          title="没有这张案卷。"
          description="它可能已经被删除，或从未被收录。去问诊档案找一找吧。"
        />
      );
    }
    return (
      <div className="page detail-page">
        <div className="container case-loading">
          <ErrorState message={errorMessage(query.error)} onRetry={() => query.refetch()} />
          <Link to="/consultations" className="text-link">
            <ArrowLeft size={15} aria-hidden="true" />
            回到问诊档案
          </Link>
        </div>
      </div>
    );
  }

  const detail = query.data;
  const analysis = detail.analysis;
  const completed = detail.status === 'COMPLETED';
  const recommendations = analysis?.recommendations ?? [];
  const activeRecommendations = grouped[tab];
  const maxScore = activeRecommendations.reduce(
    (highest, recommendation) => Math.max(highest, recommendation.score),
    0,
  );
  const pendingAction = reanalyzeMutation.isPending || completeMutation.isPending;
  const recap = [
    { label: '现病史', value: detail.presentIllness },
    { label: '望诊', value: detail.inspection },
    { label: '闻诊', value: detail.auscultation },
    { label: '问诊', value: detail.inquiry },
    { label: '切诊', value: detail.palpation },
  ];
  const patientLine = [
    detail.patientName || '未署名',
    genderLabel(detail.gender),
    detail.age !== null && detail.age !== undefined ? detail.age + ' 岁' : null,
    '案卷 #' + String(detail.id).padStart(4, '0'),
  ].filter(Boolean);

  const reanalyze = () => {
    setActionError(null);
    reanalyzeMutation.mutate(undefined, {
      onError: (error) => setActionError(errorMessage(error)),
    });
  };

  const complete = () => {
    setActionError(null);
    completeMutation.mutate(undefined, {
      onError: (error) => setActionError(errorMessage(error)),
    });
  };

  const remove = () => {
    if (!window.confirm('删除后不可恢复。确定删除这份问诊记录吗？')) {
      return;
    }
    setActionError(null);
    deleteMutation.mutate(detail.id, {
      onSuccess: () => {
        navigate('/consultations', { state: { notice: '已删除这份问诊记录。' } });
      },
      onError: (error) => setActionError(errorMessage(error)),
    });
  };

  return (
    <div className="page detail-page">
      <div className="container">
        <nav className="crumbs" aria-label="面包屑">
          <Link to="/">首页</Link>
          <span aria-hidden="true">/</span>
          <Link to="/consultations">问诊档案</Link>
          <span aria-hidden="true">/</span>
          <span>案卷 #{String(detail.id).padStart(4, '0')}</span>
        </nav>

        <header className="case-head">
          <div className="case-head__top">
            <div className="case-head__meta">
              <StatusBadge status={detail.status} />
              <span className="case-head__date">{formatDateTime(detail.createdAt)}</span>
            </div>
            {!completed ? (
              <button
                type="button"
                className="btn btn--ghost btn--sm"
                onClick={() => setEditing(true)}
              >
                <PencilLine size={15} aria-hidden="true" />
                补充四诊
              </button>
            ) : (
              <span className="case-head__sealed" aria-label="已归档">
                已归档
              </span>
            )}
          </div>
          <h1 className="case-head__title">{detail.chiefComplaint}</h1>
          <p className="case-head__patient">
            {patientLine.map((item, index) => (
              <span key={item}>
                {index > 0 ? <i aria-hidden="true">·</i> : null}
                {item}
              </span>
            ))}
          </p>
        </header>

        {created ? (
          <InlineAlert tone="success" role="status">
            已收录这份问诊，并完成了一次规则匹配。下面的线索和参考条目都来自这次分析。
          </InlineAlert>
        ) : null}

        <UrgentBanner notice={analysis?.safetyNotice} signs={analysis?.urgentSigns ?? []} />

        <div className="case-layout">
          <div className="case-main">
            <section className="case-block" aria-labelledby="terms-heading">
              <div className="case-block__head">
                <div>
                  <p className="eyebrow">01 · 线索 / TERMS</p>
                  <h2 id="terms-heading">已识别的线索</h2>
                </div>
                <span className="case-block__count">{analysis?.matchedTerms.length ?? 0} 个</span>
              </div>
              {analysis?.matchedTerms.length ? (
                <ol className="term-cloud">
                  {analysis.matchedTerms.map((term, index) => (
                    <li key={term}>
                      <span className="term-cloud__index" aria-hidden="true">
                        {String(index + 1).padStart(2, '0')}
                      </span>
                      {term}
                    </li>
                  ))}
                </ol>
              ) : (
                <p className="case-block__empty">
                  暂时没有识别到明确的症状词。补充更具体的描述，或在主诉里加上部位、时间与感觉，再试一次。
                </p>
              )}
              <p className="case-block__note">
                这些词来自症状词表与原文短语的归一，仅用于检索与解释，不是诊断结论。
              </p>
            </section>

            <section className="case-block" aria-labelledby="references-heading">
              <div className="case-block__head">
                <div>
                  <p className="eyebrow">02 · 参考 / REFERENCES</p>
                  <h2 id="references-heading">可翻看的原文与出处</h2>
                </div>
                <span className="case-block__count">{recommendations.length} 条</span>
              </div>

              <div className="reference-tabs" role="tablist" aria-label="参考资料类型">
                {SOURCE_ORDER.map((source) => {
                  const count = grouped[source].length;
                  return (
                    <button
                      key={source}
                      type="button"
                      role="tab"
                      id={'reference-tab-' + source}
                      aria-selected={tab === source}
                      aria-controls="reference-panel"
                      className="reference-tab"
                      data-source={source}
                      onClick={() => setTab(source)}
                    >
                      <span className="reference-tab__seal" aria-hidden="true">
                        {SOURCE_META[source].seal}
                      </span>
                      <span>{SOURCE_META[source].label}</span>
                      <span className="reference-tab__count">{count}</span>
                    </button>
                  );
                })}
              </div>

              <div
                id="reference-panel"
                role="tabpanel"
                aria-labelledby={'reference-tab-' + tab}
                className="reference-panel"
              >
                {activeRecommendations.length > 0 ? (
                  <div className="recommendation-grid">
                    {activeRecommendations.map((recommendation, index) => (
                      <RecommendationCard
                        key={recommendation.source + '-' + recommendation.id}
                        recommendation={recommendation}
                        rank={index + 1}
                        maxScore={maxScore}
                      />
                    ))}
                  </div>
                ) : (
                  <EmptyState
                    eyebrow="NO MATCH IN THIS SOURCE"
                    title={'这一类的知识里，暂时没有对上号。'}
                    description="换一个 source 看看；或者回去补充一点四诊信息，再分析一次。"
                  />
                )}
              </div>
              <p className="case-block__note">
                规则匹配分只表示症状词命中的权重，不代表疗效、安全性或病情可能性。任何用药与处置请咨询执业医师。
              </p>
            </section>

            <details className="case-recap">
              <summary>查看本次采集的完整信息</summary>
              <dl>
                {recap.map((row) => (
                  <div key={row.label}>
                    <dt>{row.label}</dt>
                    <dd>{row.value || '未填写'}</dd>
                  </div>
                ))}
              </dl>
            </details>
          </div>

          <aside className="case-side" aria-label="分析手记与操作">
            <div className="case-side__sticky">
              <div className="side-card">
                <div className="side-card__top">
                  <div>
                    <p className="eyebrow">READING NOTE</p>
                    <h2>分析手记</h2>
                  </div>
                </div>

                <dl className="case-facts">
                  <div>
                    <dt>命中线索</dt>
                    <dd>{analysis?.matchedTerms.length ?? 0}</dd>
                  </div>
                  <div>
                    <dt>参考条目</dt>
                    <dd>{detail.recommendationCount ?? recommendations.length}</dd>
                  </div>
                  <div>
                    <dt>最近分析</dt>
                    <dd>{formatDateTime(detail.analyzedAt)}</dd>
                  </div>
                </dl>

                <p className="case-side__version">
                  规则版本 <code>{analysis?.algorithmVersion ?? '—'}</code>
                </p>

                {actionError ? <InlineAlert tone="error">{actionError}</InlineAlert> : null}

                {!completed ? (
                  <div className="case-actions">
                    <button
                      type="button"
                      className="btn btn--primary btn--block"
                      onClick={() => setEditing(true)}
                      disabled={pendingAction}
                    >
                      <PencilLine size={16} aria-hidden="true" />
                      补充四诊
                    </button>
                    <button
                      type="button"
                      className="btn btn--ghost btn--block"
                      onClick={reanalyze}
                      disabled={pendingAction}
                    >
                      {reanalyzeMutation.isPending ? (
                        <LoaderCircle className="spin" size={16} aria-hidden="true" />
                      ) : (
                        <RotateCcw size={16} aria-hidden="true" />
                      )}
                      {reanalyzeMutation.isPending ? '正在重算…' : '重新分析'}
                    </button>
                    <button
                      type="button"
                      className="btn btn--ghost btn--block"
                      onClick={complete}
                      disabled={pendingAction}
                    >
                      {completeMutation.isPending ? (
                        <LoaderCircle className="spin" size={16} aria-hidden="true" />
                      ) : (
                        <Check size={16} aria-hidden="true" />
                      )}
                      {completeMutation.isPending ? '正在归档…' : '标记为完成'}
                    </button>
                    <p className="case-actions__hint">完成后这份案卷会变为只读，不能再修改或重算。</p>
                  </div>
                ) : (
                  <div className="sealed-note">
                    <span className="sealed-note__stamp" aria-hidden="true">
                      已
                    </span>
                    <div>
                      <strong>这份案卷已归档。</strong>
                      <p>可以继续查看，但不能再补充四诊或重新分析。</p>
                    </div>
                  </div>
                )}

                <p className="case-side__disclaimer">
                  {analysis?.disclaimer ?? FALLBACK_DISCLAIMER}
                </p>
              </div>

              <button
                type="button"
                className="delete-link"
                onClick={remove}
                disabled={deleteMutation.isPending}
              >
                <Trash2 size={14} aria-hidden="true" />
                {deleteMutation.isPending ? '正在删除…' : '删除此次问诊'}
              </button>
              <p className="case-side__foot">岐黄知识参考 · 不是医疗诊断</p>
            </div>
          </aside>
        </div>
      </div>

      {editing ? <IntakeSheet detail={detail} onClose={() => setEditing(false)} /> : null}
    </div>
  );
}
